# BARF Store — DB Schemas

See `db-schema.html` in this folder for the interactive visual diagram.

---

## Design Principles

- **One schema per service** — no service queries another service's DB directly
- **Cross-service IDs** — stored as plain `BIGINT` with no FK constraints across DBs; integrity enforced at the service layer
- **Price/name snapshots** — `cart_items` and `order_items` snapshot `product_name` and `unit_price` at the time of the action so historical records are never affected by catalogue changes
- **JSONB for shipping address** — orders snapshot the full address as JSONB so address edits don't mutate order history
- **Flyway** — all schemas managed via versioned migration files under `src/main/resources/db/migration/`

---

## products_db (product-service)

| Table | Purpose |
|---|---|
| `animal_types` | Dog, Cat, Fish, Lizard, Bird — drives product filtering |
| `categories` | Product categories scoped per animal type |
| `products` | All BARF products (proteins, organs, worms, tenebrios, etc.) |
| `inventory` | Stock levels per product, with reserved quantity for in-cart items |

Migration: `V1__init_products_schema.sql`

---

## orders_db (order-service)

| Table | Purpose |
|---|---|
| `carts` | Active shopping sessions per customer |
| `cart_items` | Line items in a cart (price snapshot included) |
| `orders` | Confirmed orders with status lifecycle |
| `order_items` | Line items per order (price snapshot included) |
| `payments` | Payment records — supports STRIPE, PAYPAL, VISANET via strategy pattern |

Migration: `V1__init_orders_schema.sql`

### Order Status Lifecycle
```
PENDING → PAID → PROCESSING → SHIPPED → DELIVERED
                                      ↘ CANCELLED / REFUNDED
```

### Payment processors (payments.processor)
`STRIPE` · `PAYPAL` · `VISANET` — see `adr/002-payment-strategy-pattern.md`

---

## customers_db (customer-service)

| Table | Purpose |
|---|---|
| `customers` | User accounts with hashed passwords |
| `addresses` | Multiple saved addresses per customer |
| `refresh_tokens` | JWT refresh token store with revocation support |

Migration: `V1__init_customers_schema.sql`

---

## Flyway File Locations

```
services/
  product-service/src/main/resources/db/migration/
    V1__init_products_schema.sql
  order-service/src/main/resources/db/migration/
    V1__init_orders_schema.sql
  customer-service/src/main/resources/db/migration/
    V1__init_customers_schema.sql
```

Future migrations follow the pattern: `V2__<description>.sql`, `V3__<description>.sql` etc.
