package com.billbridge.controller;

import com.billbridge.exception.ApiException;
import com.billbridge.storage.LocalDocumentStorage;
import com.billbridge.util.FileSniffer;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Serves local-storage links. Only exists when storage.type=local; with S3/MinIO the presigned URL goes straight to the bucket. */
@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Hidden
@ConditionalOnProperty(name = "billbridge.storage.type", havingValue = "local", matchIfMissing = true)
public class DocumentDownloadController {

    private final LocalDocumentStorage storage;

    @GetMapping("/download")
    public ResponseEntity<byte[]> download(@RequestParam String key, @RequestParam long exp, @RequestParam String sig) {
        if (!storage.verify(key, exp, sig)) {
            throw ApiException.forbidden("INVALID_OR_EXPIRED_LINK", "This link is invalid or has expired");
        }
        String contentType = FileSniffer.fromKey(key).map(FileSniffer.DocType::contentType).orElse("application/octet-stream");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"document\"")
                .body(storage.load(key));
    }
}
