package com.barfstore.order.payment;

import com.barfstore.order.model.PaymentMethod;

public interface PaymentProcessor {

  PaymentResult process(PaymentRequest request);
  PaymentMethod supportedMethod();

}
