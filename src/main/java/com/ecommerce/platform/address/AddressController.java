package com.ecommerce.platform.address;

import com.ecommerce.platform.address.dto.AddressRequest;
import com.ecommerce.platform.address.dto.AddressResponse;
import com.ecommerce.platform.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customer/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public List<AddressResponse> list(@AuthenticationPrincipal AuthenticatedUser principal) {
        return addressService.list(principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AddressResponse create(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody AddressRequest request
    ) {
        return addressService.create(principal, request);
    }

    @GetMapping("/{addressId}")
    public AddressResponse get(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID addressId
    ) {
        return addressService.get(principal, addressId);
    }

    @PutMapping("/{addressId}")
    public AddressResponse update(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID addressId,
            @Valid @RequestBody AddressRequest request
    ) {
        return addressService.update(principal, addressId, request);
    }

    @PutMapping("/{addressId}/default")
    public AddressResponse setDefault(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID addressId
    ) {
        return addressService.setDefault(principal, addressId);
    }

    @DeleteMapping("/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @PathVariable UUID addressId
    ) {
        addressService.delete(principal, addressId);
    }
}
