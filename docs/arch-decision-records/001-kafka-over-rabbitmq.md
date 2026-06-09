# ADR 001 — Kafka over RabbitMQ

**Date**: 2024  
**Status**: Accepted

## Context
The system requires async messaging between microservices (order events, inventory updates, notifications). Two candidates were evaluated: Apache Kafka and RabbitMQ.

## Decision
Use **Apache Kafka** as the event bus.

## Reasons
- Backend Developer already has experience with Kafka — zero learning curve
- Kafka's durable, replayable log is better suited for order/payment events where auditability matters
- Easier to scale consumers independently per topic
- Better fit if event sourcing patterns are adopted in the future

## Trade-offs
- Heavier than RabbitMQ for a POC (requires Zookeeper or KRaft)
- More operational complexity on K3s
- Mitigated by using the Bitnami Kafka Helm chart

## Topics
| Topic | Producer | Consumer |
|---|---|---|
| `order.placed` | order-service | notification-service |
| `order.updated` | order-service | notification-service |
| `inventory.update` | order-service | product-service |
| `notification.send` | any service | notification-service |
