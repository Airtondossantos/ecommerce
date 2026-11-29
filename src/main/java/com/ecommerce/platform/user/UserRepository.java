package com.ecommerce.platform.user;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    boolean existsByStore_IdAndEmailIgnoreCase(UUID storeId, String email);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByStore_IdAndEmailIgnoreCase(UUID storeId, String email);

    @EntityGraph(attributePaths = {"store", "roles"})
    Optional<User> findWithStoreAndRolesById(UUID id);

    Optional<User> findByIdAndStore_Id(UUID id, UUID storeId);
}
