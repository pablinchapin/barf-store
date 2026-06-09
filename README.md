# BARF Store — Local Dev Smoke Test

## Prerequisites

- Docker Desktop / Colima running
- Java 21 (via sdkman: `sdk use java 21.0.4-tem`)
- Maven wrapper available (`./mvnw`)

---

## Step 1 — Build barf-common and install it locally

```bash
cd barf-store
./mvnw -f libs/barf-common/pom.xml install -DskipTests
```

---

## Step 2 — Start infrastructure only

```bash
docker compose up -d postgres redis zookeeper kafka mailpit
```

Wait ~20 seconds, then verify everything is healthy:

```bash
docker compose ps
```

All four containers should show `healthy`. If any show `starting`, wait a bit more and run again.

---

## Step 3 — Verify PostgreSQL databases were created

```bash
docker exec -it barf-postgres psql -U barf -c "\l"
```

You should see all five databases listed:

| Database         | Owner |
|------------------|-------|
| customerdb       | barf  |
| productdb        | barf  |
| orderdb          | barf  |
| notificationdb   | barf  |
| petdb            | barf  |

---

## Step 4 — Start services one at a time

Starting services individually makes it easier to spot which one fails and why.

```bash
docker compose build customer-service ## This is only required if we change code
docker compose up -d customer-service
docker compose logs -f customer-service
```

Wait until you see `Started CustomerServiceApplication` in the logs, then `Ctrl+C` and move to the next:

```bash
docker compose build product-service
docker compose up -d product-service
docker compose logs -f product-service
```

```bash
docker compose build pet-service
docker compose up -d pet-service
docker compose logs -f pet-service
```

```bash
docker compose build order-service
docker compose up -d order-service
docker compose logs -f order-service
```

```bash
docker compose build notification-service
docker compose up -d notification-service
docker compose logs -f notification-service
```

```bash
docker compose build api-gateway
docker compose up -d api-gateway
docker compose logs -f api-gateway
```

---

## Step 5 — Quick endpoint smoke test via curl

### 5.1 — Verify gateway rejects unauthenticated requests

```bash
curl -i http://localhost:8090/api/v1/pets
# Expected: HTTP 401 Unauthorized
```

### 5.2 — Register a customer

```bash
curl -i -X POST http://localhost:8090/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "pablo@barfstore.com",
    "password": "Test1234!",
    "firstName": "Pablo",
    "lastName": "Vargas",
    "phone": "50212345678"
  }'
```

Copy the `accessToken` from the response body.

### 5.3 — Authenticated requests

```bash
export TOKEN="paste_access_token_here"
```

**Create a pet:**

```bash
curl -i -X POST http://localhost:8090/api/v1/pets \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "name": "Rex",
    "species": "DOG",
    "breed": "Labrador",
    "birthdate": "2020-03-15",
    "currentWeightKg": 20.000,
    "activityLevel": "MODERATE",
    "sterilized": false,
    "lifeStage": "ADULT",
    "breedSize": "LARGE"
  }'
```

**Get BARF diet recommendation:**

```bash
curl -i http://localhost:8090/api/v1/pets/1/diet \
  -H "Authorization: Bearer $TOKEN"
```

**List your pets:**

```bash
curl -i http://localhost:8090/api/v1/pets \
  -H "Authorization: Bearer $TOKEN"
```

**Add a weight record:**

```bash
curl -i -X POST http://localhost:8090/api/v1/pets/1/weight \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "weightKg": 20.500,
    "measuredAt": "2025-05-22",
    "notes": "Monthly check"
  }'
```

---

## Useful commands

```bash
# View all running containers and their health
docker compose ps

# Tail logs for a specific service
docker compose logs -f <service-name>

# Restart a single service after code change
docker compose up -d --build <service-name>

# Stop everything and remove volumes (full reset)
docker compose down -v

# Stop everything but keep volumes (data preserved)
docker compose down

# Open a psql shell
docker exec -it barf-postgres psql -U barf -d petdb

# Open a Redis shell
docker exec -it barf-redis redis-cli -a redis1234
```

---

## Troubleshooting

| Symptom | Likely cause | Fix |
|---------|-------------|-----|
| Service exits immediately | Wrong DB env var | Check `docker compose logs <service>` for Flyway errors |
| `Connection refused` on port 8090 | Gateway not started | `docker compose up -d api-gateway` |
| `401` on all requests | JWT secret mismatch | Verify `JWT_SECRET` is identical across all services in `.env` |
| Flyway migration fails | Schema already exists with conflicts | `docker compose down -v` and restart |
| Kafka consumer not connecting | Kafka not yet healthy | Wait for `docker compose ps` to show kafka as `healthy` |