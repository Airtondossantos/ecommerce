package com.ecommerce.platform.address;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AddressRepository extends JpaRepository<Address, UUID> {

    List<Address> findAllByCustomer_IdOrderByDefaultAddressDescCreatedAtDesc(UUID customerId);

    List<Address> findAllByCustomer_IdOrderByCreatedAtDesc(UUID customerId);

    Optional<Address> findByIdAndCustomer_Id(UUID id, UUID customerId);
}
