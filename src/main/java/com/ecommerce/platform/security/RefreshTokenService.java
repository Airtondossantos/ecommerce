package com.ecommerce.platform.security;

import com.ecommerce.platform.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenHasher tokenHasher;
    private final long lifetimeSeconds;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            TokenHasher tokenHasher,
            @Value("${app.security.jwt.refresh-token-days}") long lifetimeDays
    ) {
        if (lifetimeDays <= 0) {
            throw new IllegalArgumentException("JWT refresh-token lifetime must be positive");
        }
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenHasher = tokenHasher;
        this.lifetimeSeconds = Math.multiplyExact(lifetimeDays, 86_400);
    }

    @Transactional
    public IssuedRefreshToken issue(User user, UUID familyId) {
        Instant now = Instant.now();
        refreshTokenRepository.deleteAllByExpiresAtBefore(now);

        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        Instant expiresAt = now.plusSeconds(lifetimeSeconds);

        refreshTokenRepository.save(new RefreshToken(user, familyId, tokenHasher.hash(rawToken), expiresAt));
        return new IssuedRefreshToken(rawToken, lifetimeSeconds);
    }

    @Transactional
    public Rotation rotate(String rawToken) {
        Instant now = Instant.now();
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHashForUpdate(tokenHasher.hash(rawToken))
                .orElse(null);
        if (refreshToken == null) {
            return Rotation.rejected();
        }
        if (!refreshToken.isValidAt(now)) {
            if (refreshToken.isRevoked()) {
                revokeFamily(refreshToken.getFamilyId(), now);
            }
            return Rotation.rejected();
        }

        User user = refreshToken.getUser();
        if (!user.isActive() || !user.getStore().isActive()) {
            revokeFamily(refreshToken.getFamilyId(), now);
            return Rotation.rejected();
        }

        refreshToken.revoke(now);
        return new Rotation(user, refreshToken.getFamilyId(), true);
    }

    @Transactional
    public void revokeAllSessions(String rawToken) {
        Instant now = Instant.now();
        refreshTokenRepository.findByTokenHashForUpdate(tokenHasher.hash(rawToken))
                .filter(token -> token.isValidAt(now))
                .ifPresent(token -> {
                    token.getUser().invalidateAuthentication();
                    token.revoke(now);
                    refreshTokenRepository.revokeActiveTokensByUserId(token.getUser().getId(), now);
                });
    }

    private void revokeFamily(UUID familyId, Instant revokedAt) {
        refreshTokenRepository.revokeActiveTokensByFamilyId(familyId, revokedAt);
    }

    public record IssuedRefreshToken(String value, long expiresIn) {
    }

    public record Rotation(User user, UUID familyId, boolean valid) {
        private static Rotation rejected() {
            return new Rotation(null, null, false);
        }
    }
}
