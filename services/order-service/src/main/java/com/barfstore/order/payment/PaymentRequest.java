package com.barfstore.order.payment;

import com.barfstore.order.model.PaymentMethod;
import java.math.BigDecimal;

public record PaymentRequest(
    Long orderId,
    Long customerId,
    BigDecimal amount,
    PaymentMethod paymentMethod,
    String currency
) {}
