package com.ecommerce.platform.address.dto;

import com.ecommerce.platform.address.Address;

import java.time.Instant;
import java.util.UUID;

public record AddressResponse(
        UUID id,
        String recipientName,
        String street,
        String number,
        String complement,
        String district,
        String city,
        String stateProvince,
        String countryCode,
        String postalCode,
        boolean defaultAddress,
        Instant createdAt
) {
    public static AddressResponse from(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getRecipientName(),
                address.getStreet(),
                address.getNumber(),
                address.getComplement(),
                address.getDistrict(),
                address.getCity(),
                address.getStateProvince(),
                address.getCountryCode(),
                address.getPostalCode(),
                address.isDefaultAddress(),
                address.getCreatedAt()
        );
    }
}
