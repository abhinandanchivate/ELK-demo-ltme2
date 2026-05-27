# ── Build stage ───────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build

# Copy Maven wrapper + parent POM first (layer caching)
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY order-service/pom.xml order-service/

# Download deps without building (maximise cache hits)
RUN ./mvnw dependency:go-offline -pl order-service -am -q

# Copy sources and build
COPY order-service/src order-service/src
RUN ./mvnw package -pl order-service -am -DskipTests -q

# ── Runtime stage ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Non-root user for security
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=builder /build/order-service/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
