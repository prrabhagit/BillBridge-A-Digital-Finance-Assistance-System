

package com.billbridge.controller;

import com.billbridge.dto.BillDetailResponse;
import com.billbridge.dto.BillSummaryResponse;
import com.billbridge.dto.CreateBillRequest;
import com.billbridge.dto.DocumentResponse;
import com.billbridge.dto.PageResponse;
import com.billbridge.dto.PublicBillResponse;
import com.billbridge.entity.DocumentKind;
import com.billbridge.security.AuthenticatedUser;
import com.billbridge.service.BillDocumentService;
import com.billbridge.service.BillService;
import com.billbridge.service.DiscoveryService;
import com.billbridge.util.ClientInfo;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/bills")
@RequiredArgsConstructor
@Tag(name = "Bills")
public class BillController {

    private final BillService billService;
    private final BillDocumentService documentService;
    private final DiscoveryService discovery;

    // ---------- applicant ----------

    @PostMapping
    @PreAuthorize("hasRole('APPLICANT')")
    @ResponseStatus(HttpStatus.CREATED)
    public BillDetailResponse create(@AuthenticationPrincipal AuthenticatedUser me,
                                     @Valid @RequestBody CreateBillRequest request, HttpServletRequest http) {
        return billService.create(me.id(), request, ClientInfo.from(http));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('APPLICANT')")
    public PageResponse<BillSummaryResponse> mine(@AuthenticationPrincipal AuthenticatedUser me,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return billService.mine(me.id(), pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('APPLICANT')")
    public BillDetailResponse get(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        return billService.getOwned(id, me.id());
    }

    /** multipart/form-data: part "document" (JPEG, PNG or PDF, max 5 MB) plus optional ?kind=BILL|SUPPORTING|QR_EVIDENCE */
    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('APPLICANT')")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse upload(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                   @RequestPart("document") MultipartFile document,
                                   @RequestParam(defaultValue = "BILL") DocumentKind kind, HttpServletRequest http) {
        return documentService.upload(id, me.id(), document, kind, ClientInfo.from(http));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('APPLICANT')")
    public BillDetailResponse cancel(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                     HttpServletRequest http) {
        return billService.cancel(id, me.id(), ClientInfo.from(http));
    }

    // ---------- public discovery ----------

    @GetMapping("/discover")
    public PageResponse<PublicBillResponse> discover(
            @RequestParam(required = false) Short categoryId,
            @RequestParam(required = false) BigDecimal minRemaining,
            @RequestParam(required = false) BigDecimal maxRemaining,
            @RequestParam(required = false) Integer dueWithinDays,
            @RequestParam(required = false) UUID regionId,
            @RequestParam(required = false) String country,
            @RequestParam(defaultValue = "priority") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return discovery.discover(new DiscoveryService.Filters(categoryId, minRemaining, maxRemaining, dueWithinDays, regionId, country),
                sort, page, size);
    }

    @GetMapping("/{id}/public")
    public PublicBillResponse publicView(@PathVariable UUID id) {
        return discovery.getPublic(id);
    }
}

