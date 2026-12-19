package com.billbridge.controller;

import com.billbridge.dto.SignedUrlResponse;
import com.billbridge.security.AuthenticatedUser;
import com.billbridge.service.BillDocumentService;
import com.billbridge.util.ClientInfo;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Documents")
public class DocumentController {

    private final BillDocumentService documents;

    /** Owner or admin only. The returned link expires (default 5 minutes) and works for exactly one file. */
    @GetMapping("/{id}/signed-url")
    public SignedUrlResponse signedUrl(@PathVariable UUID id, @AuthenticationPrincipal AuthenticatedUser me,
                                       HttpServletRequest http) {
        return documents.signedUrl(id, me, ClientInfo.from(http));
    }
}
