package com.ecommerce.platform.security;

import java.util.UUID;

public record AuthenticatedUser(UUID id, UUID storeId, String email, int authVersion) {
}
