package com.fashionstore.dto;

import java.util.List;

/**
 * Generic paginated response container for catalog and admin queries.
 */
public record PagedResult<T>(
        List<T> items,
        int page,
        int pageSize,
        long totalItems,
        int totalPages
) {
    public boolean hasPrevious() {
        return page > 1;
    }

    public boolean hasNext() {
        return page < totalPages;
    }
}
