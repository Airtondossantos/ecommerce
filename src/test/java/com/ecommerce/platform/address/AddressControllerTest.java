package com.ecommerce.platform.address;

import com.ecommerce.platform.security.dto.CustomerRegisterRequest;
import com.ecommerce.platform.store.Store;
import com.ecommerce.platform.store.StoreRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AddressControllerTest {

    private static final String ADDRESSES_URL = "/api/v1/customer/addresses";
    private static final String ADDRESS_REQUEST = """
            {
              "recipientName": "Address Recipient",
              "street": "Rua das Flores",
              "number": "123",
              "complement": "Apto 4",
              "district": "Centro",
              "city": "Sao Paulo",
              "stateProvince": "SP",
              "countryCode": "br",
              "postalCode": "01000-000"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    @Test
    void everyAddressRouteRequiresCustomerAuthentication() throws Exception {
        String addressId = UUID.randomUUID().toString();

        mockMvc.perform(get(ADDRESSES_URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(ADDRESSES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_REQUEST))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(ADDRESSES_URL + "/" + addressId)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(ADDRESSES_URL + "/" + addressId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_REQUEST))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put(ADDRESSES_URL + "/" + addressId + "/default"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete(ADDRESSES_URL + "/" + addressId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCanManageOnlyTheirOwnAddresses() throws Exception {
        Store store = createStore();
        String ownerToken = registerCustomer(store, "owner@example.com");
        String otherCustomerToken = registerCustomer(store, "other@example.com");

        MvcResult firstCreate = mockMvc.perform(post(ADDRESSES_URL)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.defaultAddress").value(true))
                .andExpect(jsonPath("$.countryCode").value("BR"))
                .andReturn();
        String firstAddressId = addressId(firstCreate);

        MvcResult secondCreate = mockMvc.perform(post(ADDRESSES_URL)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_REQUEST.replace("123", "456")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.defaultAddress").value(false))
                .andReturn();
        String secondAddressId = addressId(secondCreate);

        mockMvc.perform(get(ADDRESSES_URL)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get(ADDRESSES_URL + "/" + firstAddressId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value("123"));
        mockMvc.perform(put(ADDRESSES_URL + "/" + secondAddressId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_REQUEST.replace("Sao Paulo", "Campinas")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Campinas"))
                .andExpect(jsonPath("$.defaultAddress").value(false));

        mockMvc.perform(get(ADDRESSES_URL + "/" + firstAddressId)
                        .header("Authorization", "Bearer " + otherCustomerToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(ADDRESSES_URL + "/" + firstAddressId)
                        .header("Authorization", "Bearer " + otherCustomerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_REQUEST))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(ADDRESSES_URL + "/" + firstAddressId + "/default")
                        .header("Authorization", "Bearer " + otherCustomerToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(ADDRESSES_URL + "/" + firstAddressId)
                        .header("Authorization", "Bearer " + otherCustomerToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(ADDRESSES_URL)
                        .header("Authorization", "Bearer " + otherCustomerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_REQUEST))
                .andExpect(status().isCreated());

        mockMvc.perform(put(ADDRESSES_URL + "/" + secondAddressId + "/default")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultAddress").value(true));
        mockMvc.perform(get(ADDRESSES_URL + "/" + firstAddressId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultAddress").value(false));

        mockMvc.perform(delete(ADDRESSES_URL + "/" + secondAddressId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(ADDRESSES_URL + "/" + firstAddressId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultAddress").value(true));
        mockMvc.perform(delete(ADDRESSES_URL + "/" + firstAddressId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(ADDRESSES_URL)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void addressRoutesRejectInvalidPayloadsAndUnknownAddresses() throws Exception {
        String token = registerCustomer(createStore(), "validation@example.com");

        mockMvc.perform(post(ADDRESSES_URL)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientName\":\"\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get(ADDRESSES_URL + "/" + UUID.randomUUID())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    private Store createStore() {
        return storeRepository.saveAndFlush(new Store("Address Store", UUID.randomUUID().toString()));
    }

    private String registerCustomer(Store store, String email) throws Exception {
        CustomerRegisterRequest request = new CustomerRegisterRequest(
                store.getId(),
                email,
                "customer-password-123",
                "Address Customer",
                null
        );
        MvcResult result = mockMvc.perform(post("/api/v1/customer-auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private String addressId(MvcResult result) throws Exception {
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertNotEquals("", response.get("id").asText());
        assertEquals("BR", response.get("countryCode").asText());
        return response.get("id").asText();
    }
}
