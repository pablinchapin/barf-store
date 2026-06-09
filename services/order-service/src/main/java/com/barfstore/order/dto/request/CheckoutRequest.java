package com.barfstore.order.dto.request;

import com.barfstore.order.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(

    @NotNull(message = "Payment method is required")
    PaymentMethod paymentMethod,
    String notes

) { }
