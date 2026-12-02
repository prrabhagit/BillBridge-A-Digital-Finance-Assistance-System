package com.billbridge.util;

import java.util.Optional;

/** Detects file type from magic bytes. The client-supplied Content-Type and filename are never trusted. */
public final class FileSniffer {

    public enum DocType {
        JPEG("jpg", "image/jpeg"), PNG("png", "image/png"), PDF("pdf", "application/pdf");

        private final String extension;
        private final String contentType;

        DocType(String extension, String contentType) {
            this.extension = extension;
            this.contentType = contentType;
        }

        public String extension() { return extension; }
        public String contentType() { return contentType; }
    }

    private FileSniffer() {}

    public static Optional<DocType> detect(byte[] b) {
        if (b == null || b.length < 4) {
            return Optional.empty();
        }
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of(DocType.JPEG);
        }
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return Optional.of(DocType.PNG);
        }
        if (b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F') {
            return Optional.of(DocType.PDF);
        }
        return Optional.empty();
    }

    public static Optional<DocType> fromKey(String storageKey) {
        for (DocType t : DocType.values()) {
            if (storageKey != null && storageKey.endsWith("." + t.extension())) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }
}
