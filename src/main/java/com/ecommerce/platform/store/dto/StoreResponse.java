package com.ecommerce.platform.store.dto;

import java.time.Instant;
import java.util.UUID;

public record StoreResponse(
        UUID id,
        String name,
        String slug,
        boolean active,
        Instant createdAt
) {
}
