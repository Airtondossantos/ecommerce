package com.ecommerce.platform.security;

public record PasswordResetRequestedEvent(String email, String fullName, String token) {
}
