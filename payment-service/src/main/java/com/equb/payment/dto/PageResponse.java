package com.equb.payment.dto;

import java.util.List;
import org.springframework.data.domain.Page;

// One page of a list, with only the fields the client needs.
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
