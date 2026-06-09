package com.barfstore.pet.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record WeightHistoryResponse(

    Long id,
    BigDecimal weightKg,
    LocalDate measuredAt,
    String notes,
    LocalDateTime createdAt

) {}
