package com.ecommerce.platform.address;

import com.ecommerce.platform.address.dto.AddressRequest;
import com.ecommerce.platform.address.dto.AddressResponse;
import com.ecommerce.platform.customer.Customer;
import com.ecommerce.platform.customer.CustomerRepository;
import com.ecommerce.platform.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AddressService {

    private final AddressRepository addressRepository;
    private final CustomerRepository customerRepository;

    public AddressService(AddressRepository addressRepository, CustomerRepository customerRepository) {
        this.addressRepository = addressRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> list(AuthenticatedUser principal) {
        Customer customer = getCustomer(principal);
        return addressRepository.findAllByCustomer_IdOrderByDefaultAddressDescCreatedAtDesc(customer.getId())
                .stream()
                .map(AddressResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressResponse get(AuthenticatedUser principal, UUID addressId) {
        Customer customer = getCustomer(principal);
        return AddressResponse.from(getAddress(customer, addressId));
    }

    @Transactional
    public AddressResponse create(AuthenticatedUser principal, AddressRequest request) {
        Customer customer = getCustomer(principal, true);
        List<Address> existing = addressRepository.findAllByCustomer_IdOrderByCreatedAtDesc(customer.getId());
        Address address = new Address(
                customer,
                request.recipientName(),
                request.street(),
                request.number(),
                request.district(),
                request.city(),
                request.stateProvince(),
                request.postalCode()
        );
        address.updateDetails(
                request.recipientName(), request.street(), request.number(), request.complement(),
                request.district(), request.city(), request.stateProvince(), request.countryCode(),
                request.postalCode()
        );
        address.setDefaultAddress(existing.stream().noneMatch(Address::isDefaultAddress));
        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse update(AuthenticatedUser principal, UUID addressId, AddressRequest request) {
        Customer customer = getCustomer(principal, true);
        Address address = getAddress(customer, addressId);
        address.updateDetails(
                request.recipientName(), request.street(), request.number(), request.complement(),
                request.district(), request.city(), request.stateProvince(), request.countryCode(),
                request.postalCode()
        );
        return AddressResponse.from(address);
    }

    @Transactional
    public AddressResponse setDefault(AuthenticatedUser principal, UUID addressId) {
        Customer customer = getCustomer(principal, true);
        Address target = getAddress(customer, addressId);
        addressRepository.findAllByCustomer_IdOrderByCreatedAtDesc(customer.getId())
                .forEach(address -> address.setDefaultAddress(address.getId().equals(target.getId())));
        return AddressResponse.from(target);
    }

    @Transactional
    public void delete(AuthenticatedUser principal, UUID addressId) {
        Customer customer = getCustomer(principal, true);
        Address target = getAddress(customer, addressId);
        boolean wasDefault = target.isDefaultAddress();
        addressRepository.delete(target);
        if (wasDefault) {
            addressRepository.findAllByCustomer_IdOrderByCreatedAtDesc(customer.getId()).stream()
                    .findFirst()
                    .ifPresent(address -> address.setDefaultAddress(true));
        }
    }

    private Customer getCustomer(AuthenticatedUser principal) {
        return getCustomer(principal, false);
    }

    private Customer getCustomer(AuthenticatedUser principal, boolean lockForUpdate) {
        return (lockForUpdate
                ? customerRepository.findByUser_IdForUpdate(principal.id())
                : customerRepository.findByUser_Id(principal.id()))
                .filter(Customer::isActive)
                .filter(customer -> customer.getStore().isActive())
                .filter(customer -> customer.getStore().getId().equals(principal.storeId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer profile is not available"));
    }

    private Address getAddress(Customer customer, UUID addressId) {
        return addressRepository.findByIdAndCustomer_Id(addressId, customer.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found"));
    }
}
