package com.ecommerce.platform.security;

import com.ecommerce.platform.customer.Customer;
import com.ecommerce.platform.customer.CustomerRepository;
import com.ecommerce.platform.security.dto.AuthResponse;
import com.ecommerce.platform.security.dto.CustomerRegisterRequest;
import com.ecommerce.platform.security.dto.LoginRequest;
import com.ecommerce.platform.security.dto.RefreshRequest;
import com.ecommerce.platform.security.dto.RegisterRequest;
import com.ecommerce.platform.store.Store;
import com.ecommerce.platform.store.StoreRepository;
import com.ecommerce.platform.user.Role;
import com.ecommerce.platform.user.RoleRepository;
import com.ecommerce.platform.user.User;
import com.ecommerce.platform.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CustomerRepository customerRepository;
    private final StoreRepository storeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CustomerRepository customerRepository,
            StoreRepository storeRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.customerRepository = customerRepository;
        this.storeRepository = storeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        return registerCustomer(new CustomerRegisterRequest(
                request.storeId(),
                request.email(),
                request.password(),
                request.fullName(),
                null
        ));
    }

    @Transactional
    public AuthResponse registerCustomer(CustomerRegisterRequest request) {
        validatePasswordLength(request.password());
        String email = normalizeEmail(request.email());
        Store store = storeRepository.findById(request.storeId())
                .filter(Store::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Store not found"));
        if (userRepository.existsByStore_IdAndEmailIgnoreCase(store.getId(), email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered for this store");
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("Default CUSTOMER role is missing"));
        User user = new User(store, email, passwordEncoder.encode(request.password()), request.fullName().trim());
        user.replaceRoles(java.util.Set.of(customerRole));
        try {
            userRepository.saveAndFlush(user);
            Customer customer = customerRepository.findByStore_IdAndEmailIgnoreCase(store.getId(), email)
                    .orElseGet(() -> new Customer(
                            store,
                            request.fullName().trim(),
                            email,
                            normalizePhone(request.phone())
                    ));
            if (customer.getUser() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer already has an account");
            }
            customer.linkUser(user);
            customerRepository.saveAndFlush(customer);
            return createAuthResponse(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered for this store",
                    exception
            );
        }
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        User user = userRepository.findByStore_IdAndEmailIgnoreCase(
                        request.storeId(),
                        normalizeEmail(request.email())
                )
                .filter(User::isActive)
                .filter(candidate -> candidate.getStore().isActive())
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        return createAuthResponse(user);
    }

    @Transactional
    public AuthResponse loginCustomer(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        User user = userRepository.findByStore_IdAndEmailIgnoreCase(
                        request.storeId(),
                        normalizeEmail(request.email())
                )
                .filter(User::isActive)
                .filter(candidate -> candidate.getStore().isActive())
                .filter(candidate -> candidate.getRoles().stream()
                        .anyMatch(role -> role.getName().equals("CUSTOMER")))
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        Customer customer = customerRepository.findByStore_IdAndEmailIgnoreCase(
                        user.getStore().getId(), user.getEmail()
                )
                .orElseGet(() -> customerRepository.saveAndFlush(
                        new Customer(user.getStore(), user.getFullName(), user.getEmail(), null)
                ));
        if (customer.getUser() == null) {
            customer.linkUser(user);
        } else if (!customer.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return createAuthResponse(user);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse refresh(RefreshRequest request) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(request.refreshToken());
        if (!rotation.valid()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid refresh token");
        }
        return createAuthResponse(rotation.user(), rotation.familyId());
    }

    @Transactional
    public void logout(RefreshRequest request) {
        refreshTokenService.revokeAllSessions(request.refreshToken());
    }

    private AuthResponse createAuthResponse(User user) {
        return createAuthResponse(user, UUID.randomUUID());
    }

    private AuthResponse createAuthResponse(User user, UUID refreshTokenFamilyId) {
        RefreshTokenService.IssuedRefreshToken refreshToken =
                refreshTokenService.issue(user, refreshTokenFamilyId);
        return new AuthResponse(
                jwtService.createAccessToken(user),
                "Bearer",
                jwtService.getAccessTokenLifetimeSeconds(),
                refreshToken.value(),
                refreshToken.expiresIn(),
                user.getId(),
                user.getStore().getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRoles().stream().map(Role::getName).sorted().toList(),
                customerRepository.findByUser_Id(user.getId()).map(Customer::getId).orElse(null)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes");
        }
    }

    private String normalizePhone(String phone) {
        return phone == null || phone.isBlank() ? null : phone.trim();
    }
}
