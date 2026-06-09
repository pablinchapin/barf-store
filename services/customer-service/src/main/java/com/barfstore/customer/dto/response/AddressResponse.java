package com.barfstore.customer.dto.response;

import java.time.Instant;

public record AddressResponse(

    Long id,
    String label,
    String street,
    String city,
    String state,
    String zipCode,
    String country,
    Boolean isDefault,
    Instant createdAt

) {}
