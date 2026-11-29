package com.ecommerce.platform.user.dto;

import java.util.List;
import java.util.UUID;

public record UserRolesResponse(
        UUID userId,
        UUID storeId,
        List<String> roles
) {
}
