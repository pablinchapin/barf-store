# ── Stage 1: Build ───────────────────────────────────────────────────────────
# api-gateway is REACTIVE (WebFlux/Netty) — barf-common security does NOT apply.
# It has its own JwtAuthenticationFilter and does not depend on barf-common.
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy parent POM first — enables Maven dependency resolution across modules
COPY pom.xml                                     pom.xml

# Copy ALL module POMs so Maven can resolve the reactor
COPY libs/barf-common/pom.xml                 libs/barf-common/pom.xml
COPY services/customer-service/pom.xml        services/customer-service/pom.xml
COPY services/product-service/pom.xml         services/product-service/pom.xml
COPY services/order-service/pom.xml           services/order-service/pom.xml
COPY services/notification-service/pom.xml    services/notification-service/pom.xml
COPY services/pet-service/pom.xml             services/pet-service/pom.xml
COPY services/api-gateway/pom.xml             services/api-gateway/pom.xml

# Copy Maven wrapper
COPY .mvn  .mvn
COPY mvnw  mvnw
RUN chmod +x mvnw

# Download dependencies — cached as long as POMs don't change
RUN ./mvnw dependency:go-offline -pl services/api-gateway -am -q

# Copy source for api-gateway only — no barf-common needed
COPY services/api-gateway/src services/api-gateway/src

# 1. Install parent POM into local Maven repo (non-recursive, no modules)
# 2. Package this service
RUN ./mvnw install -N -DskipTests -q && \
    ./mvnw package spring-boot:repackage -pl services/api-gateway -DskipTests -q

# ── Stage 2: Run ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

# Non-root user for security
RUN addgroup -S barf && adduser -S barf -G barf
USER barf

WORKDIR /app

# Copy the fat JAR from the builder stage
COPY --from=builder /build/services/api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar app.jar

# JVM flags:
#   -XX:+UseContainerSupport        → respect cgroup memory/cpu limits
#   -XX:MaxRAMPercentage=75.0       → use 75% of container RAM for heap
#   -XX:+ExitOnOutOfMemoryError     → fail fast instead of limping along
#   -Djava.security.egd=...         → faster SecureRandom for JWT/UUID on Linux
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+ExitOnOutOfMemoryError", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]

EXPOSE 8090