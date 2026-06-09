# BARF Store — Architecture

## Overview
BARF Store is a pet food e-commerce platform specialising in BARF (Biologically Appropriate Raw Food) diets for dogs, cats, fish, lizards and other exotic pets.

This is a POC built as a microservices system, designed to grow organically from a solo project into a production-grade platform.

---

## System Diagram
See `architecture.html` in this folder for the interactive visual diagram.

---

## Services

| Service | Responsibility | Port |
|---|---|---|
| `api-gateway` | Routing, JWT validation, rate limiting | 8080 |
| `product-service` | Products, categories, animal types, inventory | 8081 |
| `order-service` | Cart, checkout, orders, payment orchestration | 8082 |
| `customer-service` | Auth, JWT issuing, user profiles, addresses | 8083 |
| `notification-service` | Email notifications via Kafka events | 8084 |
| `frontend` | React app served via nginx | 3000 |

---

## Communication Patterns

### Synchronous (REST)
- **Frontend → api-gateway → services**: all user-facing calls
- **Stripe webhook → order-service**: payment confirmation callbacks

### Asynchronous (Kafka)
- **order-service → notification-service**: `order.placed`, `order.updated`
- **order-service → product-service**: `inventory.update`

---

## Data Isolation
Each service owns its own PostgreSQL schema. No service queries another service's database directly. Cross-service data needs go through REST or Kafka events.

| Service | Database |
|---|---|
| product-service | `products_db` |
| order-service | `orders_db` |
| customer-service | `customers_db` |
| notification-service | stateless (no DB) |

---

## Payment Strategy
The `order-service` uses the **Strategy Pattern** for payment processing. See `adr/002-payment-strategy-pattern.md`.

Supported processors (pluggable):
- Stripe
- PayPal
- VisaNet

---

## Infrastructure
- **POC**: K3s on a single EC2 instance (t3.medium)
- **Production path**: EKS + Helm charts (same manifests)
- **Container registry**: AWS ECR
- **Object storage**: AWS S3 + CloudFront CDN
- **CI/CD**: GitHub Actions (one pipeline per service)

---

## Key Decisions
See `docs/arch-decision-records/` folder for full Architecture Decision Records.

- Kafka over RabbitMQ → `docs/arch-decision-records/001-kafka-over-rabbitmq.md`
- Payment strategy pattern → `docs/arch-decision-records/002-payment-strategy-pattern.md`
- K3s for POC → `docs/arch-decision-records/003-k3s-for-poc.md`
- Monorepo structure → `docs/arch-decision-records/004-monorepo-structure.md`
