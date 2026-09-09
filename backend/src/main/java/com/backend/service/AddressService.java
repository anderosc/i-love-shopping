package com.backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.AddressRequest;
import com.backend.dto.AddressResponse;
import com.backend.entity.Address;
import com.backend.entity.User;
import com.backend.repository.AddressRepository;

@Service
public class AddressService {
    private final AddressRepository addressRepository;

    public AddressService(AddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> findAllForUser(User user) {
        return addressRepository.findByUserIdOrderByCreatedAtAsc(user.getId()).stream()
                .map(AddressResponse::from)
                .toList();
    }

    @Transactional
    public AddressResponse create(User user, AddressRequest request) {
        validate(request);

        Address address = new Address();
        address.setUser(user);
        applyRequest(address, request);
        address = addressRepository.save(address);

        if (address.isDefaultShipping()) {
            clearDefaultShipping(user.getId(), address.getId());
        }
        if (address.isDefaultBilling()) {
            clearDefaultBilling(user.getId(), address.getId());
        }

        return AddressResponse.from(address);
    }

    @Transactional
    public AddressResponse update(User user, Long id, AddressRequest request) {
        validate(request);

        Address address = getOwnedAddress(user, id);
        boolean makeDefaultShipping = Boolean.TRUE.equals(request.defaultShipping());
        boolean makeDefaultBilling = Boolean.TRUE.equals(request.defaultBilling());
        applyRequest(address, request);

        if (makeDefaultShipping) {
            clearDefaultShipping(user.getId(), address.getId());
        }
        if (makeDefaultBilling) {
            clearDefaultBilling(user.getId(), address.getId());
        }

        return AddressResponse.from(addressRepository.save(address));
    }

    @Transactional
    public void delete(User user, Long id) {
        Address address = getOwnedAddress(user, id);
        addressRepository.delete(address);
    }

    private Address getOwnedAddress(User user, Long id) {
        return addressRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found."));
    }

    private void clearDefaultShipping(Long userId, Long excludeAddressId) {
        addressRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .filter(Address::isDefaultShipping)
                .filter(existing -> !existing.getId().equals(excludeAddressId))
                .forEach(existing -> {
                    existing.setDefaultShipping(false);
                    addressRepository.save(existing);
                });
    }

    private void clearDefaultBilling(Long userId, Long excludeAddressId) {
        addressRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .filter(Address::isDefaultBilling)
                .filter(existing -> !existing.getId().equals(excludeAddressId))
                .forEach(existing -> {
                    existing.setDefaultBilling(false);
                    addressRepository.save(existing);
                });
    }

    private void applyRequest(Address address, AddressRequest request) {
        address.setFirstName(request.firstName());
        address.setLastName(request.lastName());
        address.setCompanyName(request.companyName());
        address.setAddressLine1(request.addressLine1());
        address.setAddressLine2(request.addressLine2());
        address.setCity(request.city());
        address.setState(request.state());
        address.setPostalCode(request.postalCode());
        address.setCountryCode(request.countryCode());
        address.setPhone(request.phone());
        address.setDefaultShipping(Boolean.TRUE.equals(request.defaultShipping()));
        address.setDefaultBilling(Boolean.TRUE.equals(request.defaultBilling()));
    }

    private void validate(AddressRequest request) {
        if (request.firstName() == null || request.firstName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "First name is required.");
        }
        if (request.lastName() == null || request.lastName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Last name is required.");
        }
        if (request.addressLine1() == null || request.addressLine1().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Address line 1 is required.");
        }
        if (request.city() == null || request.city().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "City is required.");
        }
        if (request.postalCode() == null || request.postalCode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Postal code is required.");
        }
        if (request.countryCode() == null || request.countryCode().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Country code is required.");
        }
        if (request.countryCode().length() != 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Country code must be a 2-letter ISO code.");
        }
    }
}
