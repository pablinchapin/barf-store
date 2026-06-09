package com.barfstore.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressRequest(

    String label,

    @NotBlank
    String street,

    @NotBlank
    String city,

    String state,

    String zipCode,

    @NotBlank
    @Size(min = 2, max = 2)
    String country,

    Boolean isDefault

) {}
