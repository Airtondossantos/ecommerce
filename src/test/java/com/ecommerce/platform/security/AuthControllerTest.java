package com.ecommerce.platform.security;

import com.ecommerce.platform.common.api.ValidationTestController;
import com.ecommerce.platform.customer.Customer;
import com.ecommerce.platform.customer.CustomerRepository;
import com.ecommerce.platform.security.dto.CustomerRegisterRequest;
import com.ecommerce.platform.security.dto.ForgotPasswordRequest;
import com.ecommerce.platform.security.dto.LoginRequest;
import com.ecommerce.platform.security.dto.PasswordResetResponse;
import com.ecommerce.platform.security.dto.RefreshRequest;
import com.ecommerce.platform.security.dto.RegisterRequest;
import com.ecommerce.platform.security.dto.ResetPasswordRequest;
import com.ecommerce.platform.store.Store;
import com.ecommerce.platform.store.StoreRepository;
import com.ecommerce.platform.user.Role;
import com.ecommerce.platform.user.RoleRepository;
import com.ecommerce.platform.user.User;
import com.ecommerce.platform.user.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ValidationTestController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private JavaMailSender mailSender;

    @Test
    void registrationShouldHashPasswordAndReturnUsableAccessToken() throws Exception {
        Store store = createStore();
        RegisterRequest request = new RegisterRequest(
                store.getId(),
                "Customer@Example.com",
                "correct-horse-123",
                "Customer Name"
        );

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.storeId").value(store.getId().toString()))
                .andExpect(jsonPath("$.email").value("customer@example.com"))
                .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"))
                .andExpect(jsonPath("$.customerId").isNotEmpty())
                .andReturn();

        User user = userRepository.findByStore_IdAndEmailIgnoreCase(store.getId(), request.email())
                .orElseThrow();
        assertTrue(customerRepository.findByUser_Id(user.getId()).isPresent());
        assertNotEquals(request.password(), user.getPasswordHash());
        assertTrue(passwordEncoder.matches(request.password(), user.getPasswordHash()));

        String accessToken = objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
        mockMvc.perform(post("/api/v1/test/validation")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Valid\",\"email\":\"valid@example.com\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void loginShouldAuthenticateAndRejectIncorrectPassword() throws Exception {
        Store store = createStore();
        RegisterRequest registration = new RegisterRequest(
                store.getId(),
                "login@example.com",
                "correct-horse-123",
                "Login User"
        );
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isCreated());

        LoginRequest login = new LoginRequest(store.getId(), "LOGIN@example.com", "correct-horse-123");
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.email").value("login@example.com"))
                .andReturn();

        String loginRefreshToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("refreshToken").asText();
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshRequest(loginRefreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        LoginRequest invalidLogin = new LoginRequest(store.getId(), login.email(), "wrong-password");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidLogin)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationShouldRejectDuplicateEmailWithinStore() throws Exception {
        Store store = createStore();
        RegisterRequest request = new RegisterRequest(
                store.getId(),
                "duplicate@example.com",
                "correct-horse-123",
                "Duplicate User"
        );
        String payload = objectMapper.writeValueAsString(request);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict());
    }

    @Test
    void refreshShouldRotateSingleUseTokenAndLogoutShouldRevokeSession() throws Exception {
        Store store = createStore();
        RegisterRequest registration = new RegisterRequest(
                store.getId(),
                "refresh@example.com",
                "correct-horse-123",
                "Refresh User"
        );
        MvcResult registrationResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isCreated())
                .andReturn();
        String oldRefreshToken = objectMapper.readTree(registrationResult.getResponse().getContentAsString())
                .get("refreshToken").asText();

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshRequest(oldRefreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshExpiresIn").isNumber())
                .andReturn();
        String newRefreshToken = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
                .get("refreshToken").asText();
        assertNotEquals(oldRefreshToken, newRefreshToken);

        String oldTokenPayload = objectMapper.writeValueAsString(new RefreshRequest(oldRefreshToken));
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(oldTokenPayload))
                .andExpect(status().isUnauthorized());

        String newTokenPayload = objectMapper.writeValueAsString(new RefreshRequest(newRefreshToken));
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newTokenPayload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutShouldRevokeActiveRefreshToken() throws Exception {
        Store store = createStore();
        RegisterRequest registration = new RegisterRequest(
                store.getId(),
                "logout@example.com",
                "correct-horse-123",
                "Logout User"
        );
        MvcResult registrationResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isCreated())
                .andReturn();
        String refreshToken = objectMapper.readTree(registrationResult.getResponse().getContentAsString())
                .get("refreshToken").asText();
        String accessToken = objectMapper.readTree(registrationResult.getResponse().getContentAsString())
                .get("accessToken").asText();
        String tokenPayload = objectMapper.writeValueAsString(new RefreshRequest(refreshToken));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tokenPayload))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tokenPayload))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/test/validation")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Valid\",\"email\":\"valid@example.com\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordResetShouldChangePasswordAndRevokeExistingTokens() throws Exception {
        Store store = createStore();
        RegisterRequest registration = new RegisterRequest(
                store.getId(),
                "reset@example.com",
                "original-password-123",
                "Reset User"
        );
        MvcResult registrationResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isCreated())
                .andReturn();
        String originalResponse = registrationResult.getResponse().getContentAsString();
        String accessToken = objectMapper.readTree(originalResponse).get("accessToken").asText();
        String refreshToken = objectMapper.readTree(originalResponse).get("refreshToken").asText();

        AtomicReference<SimpleMailMessage> sentEmail = new AtomicReference<>();
        CountDownLatch emailSent = new CountDownLatch(1);
        doAnswer(invocation -> {
            sentEmail.set(invocation.getArgument(0));
            emailSent.countDown();
            return null;
        }).when(mailSender).send(any(SimpleMailMessage.class));

        mockMvc.perform(post("/api/v1/auth/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ForgotPasswordRequest(store.getId(), registration.email())
                        )))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.message").value(
                        "If the account exists, password reset instructions will be sent."
                ));
        assertTrue(emailSent.await(5, TimeUnit.SECONDS));

        SimpleMailMessage capturedEmail = sentEmail.get();
        assertNotNull(capturedEmail);
        String emailText = capturedEmail.getText();
        assertNotNull(emailText);
        String resetUrl = emailText.lines()
                .filter(line -> line.startsWith("http"))
                .findFirst()
                .orElseThrow();
        String resetToken = UriComponentsBuilder.fromUriString(resetUrl)
                .build()
                .getQueryParams()
                .getFirst("token");
        assertNotNull(resetToken);

        mockMvc.perform(post("/api/v1/auth/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ResetPasswordRequest(resetToken, "new-password-123")
                        )))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/password/reset")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ResetPasswordRequest(resetToken, "another-password-123")
                        )))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/test/validation")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Valid\",\"email\":\"valid@example.com\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshRequest(refreshToken))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(store.getId(), registration.email(), "original-password-123")
                        )))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(store.getId(), registration.email(), "new-password-123")
                        )))
                .andExpect(status().isOk());
    }

    @Test
    void passwordResetRequestShouldNotRevealWhetherAccountExists() throws Exception {
        Store store = createStore();
        String existingRequest = objectMapper.writeValueAsString(
                new ForgotPasswordRequest(store.getId(), "unknown@example.com")
        );

        MvcResult result = mockMvc.perform(post("/api/v1/auth/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(existingRequest))
                .andExpect(status().isAccepted())
                .andReturn();

        PasswordResetResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                PasswordResetResponse.class
        );
        assertEquals("If the account exists, password reset instructions will be sent.", response.message());
    }

    @Test
    void onlyStoreAdminCanAssignRolesWithinTheirOwnStore() throws Exception {
        Store store = createStore();
        Store anotherStore = createStore();
        RegisterRequest adminRegistration = new RegisterRequest(
                store.getId(), "admin@example.com", "correct-horse-123", "Store Admin"
        );
        RegisterRequest userRegistration = new RegisterRequest(
                store.getId(), "staff@example.com", "correct-horse-123", "Store Staff"
        );
        RegisterRequest otherStoreUserRegistration = new RegisterRequest(
                anotherStore.getId(), "other@example.com", "correct-horse-123", "Other Store User"
        );
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminRegistration)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"));
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userRegistration)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(otherStoreUserRegistration)))
                .andExpect(status().isCreated());

        User admin = userRepository.findByStore_IdAndEmailIgnoreCase(store.getId(), adminRegistration.email())
                .orElseThrow();
        Role storeAdmin = roleRepository.findByName("STORE_ADMIN").orElseThrow();
        admin.replaceRoles(java.util.Set.of(storeAdmin));
        userRepository.saveAndFlush(admin);

        String adminAccessToken = objectMapper.readTree(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(store.getId(), adminRegistration.email(), adminRegistration.password())
                        )))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("accessToken").asText();

        User targetUser = userRepository.findByStore_IdAndEmailIgnoreCase(store.getId(), userRegistration.email())
                .orElseThrow();
        User otherStoreUser = userRepository.findByStore_IdAndEmailIgnoreCase(
                anotherStore.getId(), otherStoreUserRegistration.email()
        ).orElseThrow();
        String targetAccessToken = objectMapper.readTree(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new LoginRequest(store.getId(), userRegistration.email(), userRegistration.password())
                                )))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()
        ).get("accessToken").asText();

        mockMvc.perform(put("/api/v1/admin/users/{userId}/roles", targetUser.getId())
                        .header("Authorization", "Bearer " + targetAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"STORE_STAFF\"]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/customer/test")
                        .header("Authorization", "Bearer " + targetAccessToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/api/v1/admin/users/{userId}/roles", targetUser.getId())
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"STORE_MANAGER\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storeId").value(store.getId().toString()))
                .andExpect(jsonPath("$.roles[0]").value("STORE_MANAGER"));

        mockMvc.perform(post("/api/v1/test/validation")
                        .header("Authorization", "Bearer " + targetAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Valid\",\"email\":\"valid@example.com\"}"))
                .andExpect(status().isUnauthorized());
        String managerAccessToken = objectMapper.readTree(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(
                                        new LoginRequest(store.getId(), userRegistration.email(), userRegistration.password())
                                )))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString()
        ).get("accessToken").asText();
        mockMvc.perform(get("/api/v1/store/test")
                        .header("Authorization", "Bearer " + managerAccessToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/customer/test")
                        .header("Authorization", "Bearer " + managerAccessToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/users/{userId}/roles", otherStoreUser.getId())
                        .header("Authorization", "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"STORE_ADMIN\"]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void customerRegistrationShouldLinkCustomerToStoreAndAllowCustomerLogin() throws Exception {
        Store store = createStore();
        Customer existingCustomer = customerRepository.saveAndFlush(
                new Customer(store, "Existing Customer", "buyer@example.com", "+5511999999999")
        );
        CustomerRegisterRequest registration = new CustomerRegisterRequest(
                store.getId(),
                "BUYER@example.com",
                "customer-password-123",
                "Buyer Name",
                "+5511888888888"
        );

        MvcResult registrationResult = mockMvc.perform(post("/api/v1/customer-auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.storeId").value(store.getId().toString()))
                .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"))
                .andExpect(jsonPath("$.customerId").value(existingCustomer.getId().toString()))
                .andReturn();

        User user = userRepository.findByStore_IdAndEmailIgnoreCase(store.getId(), registration.email())
                .orElseThrow();
        assertTrue(passwordEncoder.matches(registration.password(), user.getPasswordHash()));
        Customer linkedCustomer = customerRepository.findByUser_Id(user.getId()).orElseThrow();
        assertEquals(existingCustomer.getId(), linkedCustomer.getId());
        assertEquals("Existing Customer", linkedCustomer.getFullName());

        String customerAccessToken = objectMapper.readTree(
                registrationResult.getResponse().getContentAsString()
        ).get("accessToken").asText();
        mockMvc.perform(post("/api/v1/test/validation")
                        .header("Authorization", "Bearer " + customerAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Valid\",\"email\":\"valid@example.com\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/admin/users/" + user.getId() + "/roles")
                        .header("Authorization", "Bearer " + customerAccessToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/customer-auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isConflict());
        MvcResult loginResult = mockMvc.perform(post("/api/v1/customer-auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(store.getId(), registration.email(), registration.password())
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(existingCustomer.getId().toString()))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();
        String refreshToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("refreshToken").asText();
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshRequest(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("CUSTOMER"))
                .andExpect(jsonPath("$.customerId").value(existingCustomer.getId().toString()));
        mockMvc.perform(post("/api/v1/customer-auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(store.getId(), registration.email(), "wrong-password")
                        )))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/customer-auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest(createStore().getId(), registration.email(), registration.password())
                        )))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerRegistrationShouldCreateCustomerProfileWhenNoneExists() throws Exception {
        Store store = createStore();
        CustomerRegisterRequest registration = new CustomerRegisterRequest(
                store.getId(),
                "new-customer@example.com",
                "customer-password-123",
                "New Customer",
                "+5511999999999"
        );

        MvcResult result = mockMvc.perform(post("/api/v1/customer-auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registration)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").isNotEmpty())
                .andReturn();
        User user = userRepository.findByStore_IdAndEmailIgnoreCase(store.getId(), registration.email())
                .orElseThrow();
        Customer customer = customerRepository.findByUser_Id(user.getId()).orElseThrow();

        assertEquals(store.getId(), customer.getStore().getId());
        assertEquals("New Customer", customer.getFullName());
        assertEquals("+5511999999999", customer.getPhone());
        assertEquals(customer.getId().toString(), objectMapper.readTree(
                result.getResponse().getContentAsString()
        ).get("customerId").asText());
    }

    private Store createStore() {
        String slug = UUID.randomUUID().toString();
        return storeRepository.saveAndFlush(new Store("Authentication Store", slug));
    }
}
