package com.ecommerce.platform.security;

import com.ecommerce.platform.security.dto.ForgotPasswordRequest;
import com.ecommerce.platform.security.dto.ResetPasswordRequest;
import com.ecommerce.platform.store.StoreRepository;
import com.ecommerce.platform.user.User;
import com.ecommerce.platform.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

@Service
public class PasswordResetService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final long TOKEN_LIFETIME_SECONDS = 30 * 60;

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenHasher tokenHasher;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;

    public PasswordResetService(
            UserRepository userRepository,
            StoreRepository storeRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            RefreshTokenRepository refreshTokenRepository,
            TokenHasher tokenHasher,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.storeRepository = storeRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenHasher = tokenHasher;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void requestReset(ForgotPasswordRequest request) {
        passwordResetTokenRepository.deleteExpired(Instant.now());
        storeRepository.findById(request.storeId())
                .filter(store -> store.isActive() && request.email() != null && !request.email().isBlank())
                .flatMap(store -> userRepository.findByStore_IdAndEmailIgnoreCase(
                        store.getId(),
                        normalizeEmail(request.email())
                ))
                .filter(User::isActive)
                .ifPresent(this::createResetToken);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes");
        }

        Instant now = Instant.now();
        PasswordResetToken resetToken = passwordResetTokenRepository
                .findByTokenHashForUpdate(tokenHasher.hash(request.token()))
                .filter(token -> token.isValidAt(now))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired reset token"));

        User user = resetToken.getUser();
        if (!user.isActive() || !user.getStore().isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired reset token");
        }

        resetToken.markUsed(now);
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        refreshTokenRepository.revokeActiveTokensByUserId(user.getId(), now);
        passwordResetTokenRepository.invalidateUnusedByUserId(user.getId(), now);
    }

    private void createResetToken(User user) {
        Instant now = Instant.now();
        passwordResetTokenRepository.invalidateUnusedByUserId(user.getId(), now);

        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        passwordResetTokenRepository.save(new PasswordResetToken(
                user,
                tokenHasher.hash(rawToken),
                now.plusSeconds(TOKEN_LIFETIME_SECONDS)
        ));
        eventPublisher.publishEvent(new PasswordResetRequestedEvent(user.getEmail(), user.getFullName(), rawToken));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
