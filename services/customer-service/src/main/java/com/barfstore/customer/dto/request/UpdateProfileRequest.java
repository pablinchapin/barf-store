package com.barfstore.customer.dto.request;

import jakarta.validation.constraints.NotBlank;

public record UpdateProfileRequest(
 @NotBlank
 String firstName,

 @NotBlank
 String lastName,

 @NotBlank
 String phone

){}
