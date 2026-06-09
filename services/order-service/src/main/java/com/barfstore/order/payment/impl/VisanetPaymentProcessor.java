package com.barfstore.order.payment.impl;

import com.barfstore.order.model.PaymentMethod;
import com.barfstore.order.payment.PaymentProcessor;
import com.barfstore.order.payment.PaymentRequest;
import com.barfstore.order.payment.PaymentResult;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class VisanetPaymentProcessor implements PaymentProcessor {

  private static final Logger log = LoggerFactory.getLogger(VisanetPaymentProcessor.class);

  @Override
  public PaymentResult process(PaymentRequest request) {
    log.info("Processing VisaNet payment for order {} amount {}{}",
        request.orderId(), request.currency(), request.amount());

    // TODO: integrate VisaNet API — Cybersource or direct VisaNet gateway
    String transactionId = "visanet_txn_" + UUID.randomUUID();
    log.info("VisaNet payment successful — transactionId: {}", transactionId);
    return PaymentResult.success(transactionId);
  }

  @Override
  public PaymentMethod supportedMethod() {
    return PaymentMethod.VISANET;
  }

}
