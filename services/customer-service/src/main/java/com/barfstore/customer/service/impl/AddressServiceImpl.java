package com.barfstore.customer.service.impl;

import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.common.formatter.ResourceMessages.AddressNotFound;
import com.barfstore.common.formatter.ResourceMessages.CustomerNotFound;
import com.barfstore.customer.dto.request.AddressRequest;
import com.barfstore.customer.dto.response.AddressResponse;
import com.barfstore.customer.model.Address;
import com.barfstore.customer.model.Customer;
import com.barfstore.customer.repository.AddressRepository;
import com.barfstore.customer.repository.CustomerRepository;
import com.barfstore.customer.service.AddressService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

  private final AddressRepository addressRepository;
  private final CustomerRepository customerRepository;

  @Override
  @Transactional(readOnly = true)
  public List<AddressResponse> getAddresses(Long customerId) {
    return addressRepository.findByCustomerId(customerId)
        .stream()
        .map(this::toResponse)
        .toList();
  }

  @Override
  @Transactional
  public AddressResponse addAddress(Long customerId, AddressRequest request) {
    Customer customer = findCustomer(customerId);

    if (Boolean.TRUE.equals(request.isDefault())) {
      addressRepository.clearDefaultByCustomerId(customerId);
    }

    Address address = Address.builder()
        .customer(customer)
        .label(request.label() != null ? request.label() : "Home")
        .street(request.street())
        .city(request.city())
        .state(request.state())
        .zipCode(request.zipCode())
        .country(request.country())
        .isDefault(Boolean.TRUE.equals(request.isDefault()))
        .build();

    return toResponse(addressRepository.save(address));
  }

  @Override
  @Transactional
  public AddressResponse updateAddress(Long customerId, Long addressId, AddressRequest request) {
    Address address = findByIdAndCustomer(addressId, customerId);

    if (Boolean.TRUE.equals(request.isDefault())) {
      addressRepository.clearDefaultByCustomerId(customerId);
    }

    // Only update fields that were actually provided
    if (request.label()     != null) address.setLabel(request.label());
    if (request.street()    != null) address.setStreet(request.street());
    if (request.city()      != null) address.setCity(request.city());
    if (request.state()     != null) address.setState(request.state());
    if (request.zipCode()   != null) address.setZipCode(request.zipCode());
    if (request.country()   != null) address.setCountry(request.country());
    if (request.isDefault() != null) address.setIsDefault(request.isDefault());

    return toResponse(addressRepository.save(address));
  }

  @Override
  @Transactional
  public void deleteAddress(Long customerId, Long addressId) {
    addressRepository.delete(findByIdAndCustomer(addressId, customerId));
  }

  @Override
  @Transactional
  public AddressResponse setDefault(Long customerId, Long addressId) {
    Address address = findByIdAndCustomer(addressId, customerId);
    addressRepository.clearDefaultByCustomerId(customerId);
    address.setIsDefault(true);
    return toResponse(addressRepository.save(address));
  }

  // ── private helpers ───────────────────────────────────────────────
  private Customer findCustomer(Long id) {
    return customerRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException(CustomerNotFound.CUSTOMER_NOT_FOUND, id));
  }

  private Address findByIdAndCustomer(Long addressId, Long customerId) {
    return addressRepository.findByIdAndCustomerId(addressId, customerId)
        .orElseThrow(() -> new ResourceNotFoundException(AddressNotFound.ADDRESS_NOT_FOUND, addressId));
  }

  private AddressResponse toResponse(Address a) {
    return new AddressResponse(
        a.getId(),
        a.getLabel(),
        a.getStreet(),
        a.getCity(),
        a.getState(),
        a.getZipCode(),
        a.getCountry(),
        a.getIsDefault(),
        a.getCreatedAt()
    );
  }
}
