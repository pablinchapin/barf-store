# ADR 002 — Payment Strategy Pattern

**Date**: 2024  
**Status**: Accepted

## Context
The platform needs to support multiple payment processors (Stripe, PayPal, VisaNet) without coupling business logic to any specific provider.

## Decision
Implement the **Strategy Pattern** for payment processing inside `order-service`.

## Design

```java
// Interface — the only thing order business logic knows about
public interface PaymentProcessor {
    PaymentResult process(PaymentRequest request);
    boolean supports(PaymentMethod method);
}

// Implementations
public class StripePaymentProcessor  implements PaymentProcessor { ... }
public class PayPalPaymentProcessor  implements PaymentProcessor { ... }
public class VisaNetPaymentProcessor implements PaymentProcessor { ... }

// Context — injected into order service
public class PaymentService {
    private final List<PaymentProcessor> processors;

    public PaymentResult pay(PaymentRequest request) {
        return processors.stream()
            .filter(p -> p.supports(request.getMethod()))
            .findFirst()
            .orElseThrow(() -> new UnsupportedPaymentMethodException())
            .process(request);
    }
}
```

## Benefits
- Adding a new payment processor = one new class, zero changes to existing code (Open/Closed Principle)
- Each processor is independently testable
- Processor selection driven by `PaymentMethod` enum on the request

## PaymentMethod enum
```java
public enum PaymentMethod {
    STRIPE,
    PAYPAL,
    VISANET
}
```

## Trade-offs
- Slight indirection compared to direct Stripe SDK calls
- Worth it: future processors (e.g. local payment methods) plug in with no business logic changes
