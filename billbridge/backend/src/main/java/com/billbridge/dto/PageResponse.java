package com.billbridge.dto;
import java.util.List;
import org.springframework.data.domain.Page;
/** Stable pagination envelope (Spring's PageImpl JSON shape is not a supported contract). */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    public static <T> PageResponse<T> from(Page<T> p) {
        return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
}
