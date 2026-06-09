# BARF Store — API Contracts

Full OpenAPI 3.0 specs live in `docs/api/`. You can load any `.yml` file into [Swagger Editor](https://editor.swagger.io) or Postman to explore and test interactively.

---

## Service Base URLs

| Service | Local | Via Gateway |
|---|---|---|
| product-service | `http://localhost:8081` | `http://localhost:8080/api/products` |
| order-service | `http://localhost:8082` | `http://localhost:8080/api/orders` |
| customer-service | `http://localhost:8083` | `http://localhost:8080/api/customers` |
| notification-service | internal only (no REST) | — |

---

## Authentication

All protected endpoints require a Bearer JWT in the `Authorization` header:
```
Authorization: Bearer <access_token>
```

Tokens are issued by `customer-service /auth/login` and validated by `api-gateway` before forwarding requests. Services trust the gateway — they do not re-validate JWTs independently.

Token lifecycle:
- **Access token** — short-lived (15 min)
- **Refresh token** — longer-lived (7 days), stored in `refresh_tokens` table, revocable

---

## product-service — `docs/api/product-service-api.yml`

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/animal-types` | public | List all animal types |
| GET | `/categories` | public | List categories (filter by animal type) |
| POST | `/categories` | admin | Create category |
| GET | `/products` | public | List products (paginated, filterable) |
| POST | `/products` | admin | Create product |
| GET | `/products/{id}` | public | Get product by ID |
| PUT | `/products/{id}` | admin | Update product |
| DELETE | `/products/{id}` | admin | Soft-delete product |
| GET | `/products/slug/{slug}` | public | Get product by slug |
| GET | `/inventory/{productId}` | admin | Get stock levels |
| PATCH | `/inventory/{productId}` | admin | Update stock (delta-based) |

---

## order-service — `docs/api/order-service-api.yml`

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/cart` | customer | Get active cart |
| POST | `/cart/items` | customer | Add item to cart |
| PATCH | `/cart/items/{productId}` | customer | Update item quantity |
| DELETE | `/cart/items/{productId}` | customer | Remove item from cart |
| POST | `/cart/checkout` | customer | Checkout → creates order + initiates payment |
| GET | `/orders` | customer | List own orders |
| GET | `/orders/{orderNumber}` | customer | Get order detail |
| POST | `/orders/{orderNumber}/cancel` | customer | Cancel order |
| POST | `/payments/webhook/{processor}` | public | Payment processor callback |

### Checkout flow
```
POST /cart/checkout
  → validates stock (calls product-service)
  → creates order record
  → calls PaymentProcessor.process() via strategy pattern
  → publishes order.placed to Kafka
  → returns CheckoutResponse with paymentUrl if redirect needed
```

---

## customer-service — `docs/api/customer-service-api.yml`

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/auth/register` | public | Register new account |
| POST | `/auth/login` | public | Login, receive JWT pair |
| POST | `/auth/refresh` | public | Refresh access token |
| POST | `/auth/logout` | customer | Revoke refresh token |
| GET | `/me` | customer | Get own profile |
| PUT | `/me` | customer | Update profile |
| POST | `/me/change-password` | customer | Change password |
| GET | `/me/addresses` | customer | List addresses |
| POST | `/me/addresses` | customer | Add address |
| PUT | `/me/addresses/{id}` | customer | Update address |
| DELETE | `/me/addresses/{id}` | customer | Delete address |
| PATCH | `/me/addresses/{id}/default` | customer | Set default address |

---

## notification-service — No REST API

The notification-service is **event-driven only**. It has no REST endpoints. It consumes Kafka topics:

| Topic | Action |
|---|---|
| `order.placed` | Send order confirmation email to customer |
| `order.updated` | Send order status update email |

---

## Kafka Event Schemas

### order.placed
```json
{
  "orderNumber": "BS-20240001",
  "customerId": 1,
  "customerEmail": "john@example.com",
  "totalAmount": 24.99,
  "currency": "USD",
  "items": [
    { "productName": "Chicken necks 500g", "quantity": 2, "unitPrice": 4.99 }
  ],
  "shippingAddress": { "street": "...", "city": "...", "country": "GT" },
  "createdAt": "2024-01-01T10:00:00Z"
}
```

### inventory.update
```json
{
  "productId": 42,
  "delta": -2,
  "reason": "ORDER_PLACED",
  "orderNumber": "BS-20240001"
}
```

---

## Error Response Format (all services)
```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Product with id 99 not found",
  "timestamp": "2024-01-01T10:00:00Z",
  "path": "/products/99"
}
```
