package com.ecommerce.platform.security;

import com.ecommerce.platform.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private static final String STORE_ID_CLAIM = "store_id";
    private static final String ROLES_CLAIM = "roles";
    private static final String TOKEN_TYPE_CLAIM = "token_type";
    private static final String AUTH_VERSION_CLAIM = "auth_version";

    private final SecretKey signingKey;
    private final String issuer;
    private final long accessTokenLifetimeSeconds;

    public JwtService(
            @Value("${app.security.jwt.secret}") String secret,
            @Value("${app.security.jwt.issuer}") String issuer,
            @Value("${app.security.jwt.access-token-minutes}") long accessTokenMinutes
    ) {
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes long");
        }
        if (accessTokenMinutes <= 0) {
            throw new IllegalArgumentException("JWT access-token lifetime must be positive");
        }

        this.signingKey = Keys.hmacShaKeyFor(secretBytes);
        this.issuer = issuer;
        this.accessTokenLifetimeSeconds = Math.multiplyExact(accessTokenMinutes, 60);
    }

    public String createAccessToken(User user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(accessTokenLifetimeSeconds);
        List<String> roles = user.getRoles().stream()
                .map(com.ecommerce.platform.user.Role::getName)
                .sorted()
                .toList();

        return Jwts.builder()
                .issuer(issuer)
                .subject(user.getId().toString())
                .claim(STORE_ID_CLAIM, user.getStore().getId().toString())
                .claim("email", user.getEmail())
                .claim(ROLES_CLAIM, roles)
                .claim(TOKEN_TYPE_CLAIM, "access")
                .claim(AUTH_VERSION_CLAIM, user.getAuthVersion())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Authentication parseAuthentication(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UUID userId = UUID.fromString(claims.getSubject());
        if (!"access".equals(claims.get(TOKEN_TYPE_CLAIM, String.class))) {
            throw new IllegalArgumentException("JWT is not an access token");
        }
        UUID storeId = UUID.fromString(requiredStringClaim(claims, STORE_ID_CLAIM));
        String email = requiredStringClaim(claims, "email");
        Integer authVersion = claims.get(AUTH_VERSION_CLAIM, Integer.class);
        if (authVersion == null || authVersion < 0) {
            throw new IllegalArgumentException("JWT contains an invalid authentication version");
        }
        Object rolesClaim = claims.get(ROLES_CLAIM);
        if (!(rolesClaim instanceof List<?> roles)) {
            throw new IllegalArgumentException("JWT roles claim must be a list");
        }

        List<SimpleGrantedAuthority> authorities = roles.stream()
                .map(role -> {
                    if (!(role instanceof String roleName) || roleName.isBlank()) {
                        throw new IllegalArgumentException("JWT contains an invalid role");
                    }
                    String authority = roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
                    return new SimpleGrantedAuthority(authority);
                })
                .toList();

        AuthenticatedUser principal = new AuthenticatedUser(userId, storeId, email, authVersion);
        return new UsernamePasswordAuthenticationToken(principal, null, authorities);
    }

    public long getAccessTokenLifetimeSeconds() {
        return accessTokenLifetimeSeconds;
    }

    private String requiredStringClaim(Claims claims, String claimName) {
        String value = claims.get(claimName, String.class);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("JWT is missing required claim: " + claimName);
        }
        return value;
    }
}
