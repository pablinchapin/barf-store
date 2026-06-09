package com.barfstore.customer.service;

import com.barfstore.customer.dto.request.AddressRequest;
import com.barfstore.customer.dto.response.AddressResponse;
import java.util.List;

public interface AddressService {

  List<AddressResponse> getAddresses(Long customerId);

  AddressResponse addAddress(Long customerId, AddressRequest request);

  AddressResponse updateAddress(Long customerId, Long addressId, AddressRequest request);

  void deleteAddress(Long customerId, Long addressId);

  AddressResponse setDefault(Long customerId, Long addressId);

}
