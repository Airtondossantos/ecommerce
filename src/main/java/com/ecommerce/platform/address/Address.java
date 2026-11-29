package com.ecommerce.platform.address;

import java.time.Instant;
import java.util.UUID;

import com.ecommerce.platform.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "addresses")
public class Address {

    @Id
    private UUID id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @NotBlank
    @Size(max = 100)
    @Column(name = "recipient_name", nullable = false, length = 100)
    private String recipientName;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String street;

    @NotBlank
    @Size(max = 20)
    @Column(nullable = false, length = 20)
    private String number;

    @Size(max = 100)
    @Column(length = 100)
    private String complement;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String district;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String city;

    @NotBlank
    @Size(max = 100)
    @Column(name = "state_province", nullable = false, length = 100)
    private String stateProvince;

    @NotBlank
    @Size(max = 2)
    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode = "BR";

    @NotBlank
    @Size(max = 20)
    @Column(name = "postal_code", nullable = false, length = 20)
    private String postalCode;

    @Column(name = "is_default", nullable = false)
    private boolean defaultAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Address() {
    }

    public Address(
            Customer customer,
            String recipientName,
            String street,
            String number,
            String district,
            String city,
            String stateProvince,
            String postalCode
    ) {
        this.customer = customer;
        this.recipientName = recipientName;
        this.street = street;
        this.number = number;
        this.district = district;
        this.city = city;
        this.stateProvince = stateProvince;
        this.postalCode = postalCode;
    }

    @PrePersist
    void prepareForInsert() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void updateDetails(
            String recipientName,
            String street,
            String number,
            String complement,
            String district,
            String city,
            String stateProvince,
            String countryCode,
            String postalCode
    ) {
        this.recipientName = recipientName.trim();
        this.street = street.trim();
        this.number = number.trim();
        this.complement = complement == null || complement.isBlank() ? null : complement.trim();
        this.district = district.trim();
        this.city = city.trim();
        this.stateProvince = stateProvince.trim();
        this.countryCode = countryCode.trim().toUpperCase(java.util.Locale.ROOT);
        this.postalCode = postalCode.trim();
    }

    public String getStreet() {
        return street;
    }

    public String getNumber() {
        return number;
    }

    public String getComplement() {
        return complement;
    }

    public void setComplement(String complement) {
        this.complement = complement;
    }

    public String getDistrict() {
        return district;
    }

    public String getCity() {
        return city;
    }

    public String getStateProvince() {
        return stateProvince;
    }

    public String getCountryCode() {
        return countryCode;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public boolean isDefaultAddress() {
        return defaultAddress;
    }

    public void setDefaultAddress(boolean defaultAddress) {
        this.defaultAddress = defaultAddress;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
