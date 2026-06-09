package com.barfstore.pet.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AddWeightRequest(

    @NotNull(message = "Weight is required")
    @DecimalMin(value = "0.001", message = "Weight must be positive")
    @Digits(integer = 3, fraction = 3)
    BigDecimal weightKg,

    LocalDate measuredAt,

    @Size(max = 255)
    String notes

) {}
