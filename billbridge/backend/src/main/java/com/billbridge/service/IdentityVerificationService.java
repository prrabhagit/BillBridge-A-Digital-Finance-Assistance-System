package com.billbridge.service;

import com.billbridge.audit.AuditService;
import com.billbridge.dto.AdminIdentityVerificationResponse;
import com.billbridge.dto.IdentitySubmitRequest;
import com.billbridge.dto.IdentityVerificationResponse;
import com.billbridge.dto.PageResponse;
import com.billbridge.entity.IdentityReviewStatus;
import com.billbridge.entity.IdentityStatus;
import com.billbridge.entity.IdentityVerification;
import com.billbridge.entity.User;
import com.billbridge.exception.ApiException;
import com.billbridge.repository.IdentityVerificationRepository;
import com.billbridge.repository.UserRepository;
import com.billbridge.security.HmacHasher;
import com.billbridge.storage.DocumentStorage;
import com.billbridge.util.ClientInfo;
import com.billbridge.util.FileSniffer;
import java.io.IOException;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * National ID verification by manual admin review. The platform does not call any government or KYC API:
 * automated checks need country-specific access agreements, so the 'provider' column is MANUAL_REVIEW and a
 * provider abstraction can be added per country later without schema changes.
 * The raw ID number is hashed (HMAC) and discarded; only the last 4 characters are kept for display.
 */
@Service
@RequiredArgsConstructor
public class IdentityVerificationService {

    private static final Pattern ID_NUMBER = Pattern.compile("^[\\p{L}\\p{N}/]{4,40}$");

    private final IdentityVerificationRepository verifications;
    private final UserRepository users;
    private final HmacHasher hasher;
    private final DocumentStorage storage;
    private final AuditService audit;

    public record StoredDocument(byte[] bytes, String contentType) {}

    @Transactional
    public IdentityVerificationResponse submit(UUID userId, IdentitySubmitRequest req, MultipartFile document,
                                               ClientInfo client) {
        User user = users.findById(userId).orElseThrow(() -> ApiException.unauthorized("UNAUTHENTICATED", "Unknown user"));
        if (user.getIdentityStatus() == IdentityStatus.VERIFIED) {
            throw ApiException.conflict("ALREADY_VERIFIED", "Your identity is already verified");
        }
        if (user.getIdentityStatus() == IdentityStatus.PENDING) {
            throw ApiException.conflict("ALREADY_PENDING", "A verification is already awaiting review");
        }

        byte[] bytes = readBytes(document);
        FileSniffer.DocType type = FileSniffer.detect(bytes).orElseThrow(() -> ApiException.badRequest(
                "UNSUPPORTED_DOCUMENT", "Only JPEG, PNG or PDF documents are accepted"));

        String normalized = normalize(req.idNumber());
        String hmac = hasher.hash(user.getCountryCode() + "|" + req.idType() + "|" + normalized);
        if (verifications.existsByCountryCodeAndIdTypeAndIdNumberHmacAndStatus(
                user.getCountryCode(), req.idType(), hmac, IdentityReviewStatus.APPROVED)) {
            throw ApiException.conflict("ID_ALREADY_LINKED", "This ID is already linked to another verified account");
        }

        IdentityVerification v = new IdentityVerification();
        v.setUser(user);
        v.setCountryCode(user.getCountryCode());
        v.setIdType(req.idType());
        v.setIdNumberHmac(hmac);
        v.setIdNumberLast4(normalized.substring(normalized.length() - 4));
        v.setFullNameOnId(req.fullNameOnId().trim());
        v.setDocumentStorageKey(storage.store("identity/" + userId, type.extension(), bytes));
        verifications.save(v);

        user.setIdentityStatus(IdentityStatus.PENDING);
        audit.record(userId, "IDENTITY_SUBMITTED", "IDENTITY_VERIFICATION", v.getId().toString(),
                Map.of("idType", req.idType().name()), client.ip());
        return toUserResponse(v);
    }

    @Transactional(readOnly = true)
    public IdentityVerificationResponse latestForUser(UUID userId) {
        return verifications.findFirstByUser_IdOrderByCreatedAtDesc(userId).map(this::toUserResponse)
                .orElseThrow(() -> ApiException.notFound("NO_VERIFICATION", "No identity verification submitted yet"));
    }

    // ----- admin -----

    @Transactional(readOnly = true)
    public PageResponse<AdminIdentityVerificationResponse> list(IdentityReviewStatus status, Pageable pageable) {
        return PageResponse.from(verifications.findByStatus(status, pageable).map(this::toAdminResponse));
    }

    /** Streams the stored document to a reviewing admin; every access is audited. */
    @Transactional
    public StoredDocument loadDocumentForReview(UUID id, UUID adminId, ClientInfo client) {
        IdentityVerification v = find(id);
        audit.record(adminId, "IDENTITY_DOCUMENT_VIEWED", "IDENTITY_VERIFICATION", id.toString(), Map.of(), client.ip());
        String contentType = FileSniffer.fromKey(v.getDocumentStorageKey())
                .map(FileSniffer.DocType::contentType).orElse("application/octet-stream");
        return new StoredDocument(storage.load(v.getDocumentStorageKey()), contentType);
    }

    @Transactional
    public AdminIdentityVerificationResponse approve(UUID id, UUID adminId, ClientInfo client) {
        IdentityVerification v = reviewable(id, adminId);
        if (verifications.existsByCountryCodeAndIdTypeAndIdNumberHmacAndStatus(
                v.getCountryCode(), v.getIdType(), v.getIdNumberHmac(), IdentityReviewStatus.APPROVED)) {
            throw ApiException.conflict("ID_ALREADY_LINKED", "This ID is already linked to another verified account");
        }
        v.setStatus(IdentityReviewStatus.APPROVED);
        stamp(v, adminId);
        v.getUser().setIdentityStatus(IdentityStatus.VERIFIED);
        audit.record(adminId, "IDENTITY_APPROVED", "IDENTITY_VERIFICATION", id.toString(),
                Map.of("userId", v.getUser().getId().toString()), client.ip());
        return toAdminResponse(v);
    }

    @Transactional
    public AdminIdentityVerificationResponse reject(UUID id, UUID adminId, String reason, ClientInfo client) {
        IdentityVerification v = reviewable(id, adminId);
        v.setStatus(IdentityReviewStatus.REJECTED);
        v.setRejectionReason(reason.trim());
        stamp(v, adminId);
        v.getUser().setIdentityStatus(IdentityStatus.REJECTED);
        audit.record(adminId, "IDENTITY_REJECTED", "IDENTITY_VERIFICATION", id.toString(),
                Map.of("userId", v.getUser().getId().toString()), client.ip());
        return toAdminResponse(v);
    }

    // ----- helpers -----

    private IdentityVerification reviewable(UUID id, UUID adminId) {
        IdentityVerification v = find(id);
        if (v.getStatus() != IdentityReviewStatus.PENDING) {
            throw ApiException.conflict("NOT_PENDING", "This submission has already been reviewed");
        }
        if (v.getUser().getId().equals(adminId)) {
            throw ApiException.forbidden("SELF_REVIEW", "You cannot review your own verification");
        }
        return v;
    }

    private IdentityVerification find(UUID id) {
        return verifications.findWithUserById(id)
                .orElseThrow(() -> ApiException.notFound("NOT_FOUND", "Verification not found"));
    }

    private static void stamp(IdentityVerification v, UUID adminId) {
        v.setReviewedBy(adminId);
        v.setReviewedAt(Instant.now());
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length == 0) {
                throw ApiException.badRequest("EMPTY_DOCUMENT", "The uploaded document is empty");
            }
            return bytes;
        } catch (IOException e) {
            throw ApiException.badRequest("UNREADABLE_DOCUMENT", "The uploaded document could not be read");
        }
    }

    private static String normalize(String raw) {
        String n = raw.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
        if (!ID_NUMBER.matcher(n).matches()) {
            throw ApiException.badRequest("INVALID_ID_NUMBER", "ID number contains invalid characters or is too short");
        }
        return n;
    }

    private IdentityVerificationResponse toUserResponse(IdentityVerification v) {
        return new IdentityVerificationResponse(v.getId(), v.getIdType(), v.getIdNumberLast4(), v.getStatus(),
                v.getCreatedAt(), v.getReviewedAt(), v.getRejectionReason());
    }

    private AdminIdentityVerificationResponse toAdminResponse(IdentityVerification v) {
        return new AdminIdentityVerificationResponse(v.getId(), v.getUser().getId(), v.getUser().getDisplayName(),
                v.getCountryCode(), v.getIdType(), v.getIdNumberLast4(), v.getFullNameOnId(), v.getStatus(),
                v.getCreatedAt(), v.getReviewedAt(), v.getRejectionReason());
    }
}
