# ── Stage 1: Build ───────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy parent POM first — enables Maven dependency resolution across modules
COPY pom.xml                                     pom.xml

#
## Build only barf-common + product-service, skip all other modules
## -pl  → project list (what to build)
## -am  → also make (build upstream dependencies — barf-common)
#RUN ./mvnw package -pl libs/barf-common,services/product-service -am -DskipTests -q

# Copy ALL module POMs so Maven can resolve the reactor — no src needed for siblings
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

# Download external dependencies only (barf-common not yet built)
RUN ./mvnw dependency:go-offline -pl services/product-service -am \
    --exclude-reactor-projects=libs/barf-common -q || true

# Copy sources for barf-common and this service only
COPY libs/barf-common/src               libs/barf-common/src
COPY services/product-service/src       services/product-service/src

# 1. Install parent POM
# 2. Install barf-common into local cache
# 3. Resolve product-service dependencies now that barf-common is available
# 4. Package
RUN ./mvnw install -N -DskipTests -q && \
    ./mvnw install -pl libs/barf-common -DskipTests -q && \
    ./mvnw dependency:resolve -pl services/product-service -q && \
    ./mvnw package spring-boot:repackage -pl services/product-service -DskipTests -q

# ── Stage 2: Run ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine AS runtime

# Non-root user for security
RUN addgroup -S barf && adduser -S barf -G barf
USER barf

WORKDIR /app

# Copy the fat JAR from the builder stage
COPY --from=builder /build/services/product-service/target/product-service-0.0.1-SNAPSHOT.jar app.jar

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

EXPOSE 8081