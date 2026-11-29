package com.ecommerce.platform.security.dto;

import java.util.List;
import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken,
        long refreshExpiresIn,
        UUID userId,
        UUID storeId,
        String email,
        String fullName,
        List<String> roles,
        UUID customerId
) {
}
