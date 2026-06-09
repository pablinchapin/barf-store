package com.barfstore.customer.dto.response;

import java.time.Instant;

public record CustomerResponse(

    Long id,
    String email,
    String firstName,
    String lastName,
    String phone,
    Boolean active,
    Instant createdAt

) {}
