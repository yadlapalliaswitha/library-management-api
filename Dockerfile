# ============================================================
# Stage 1 — Build
# Uses Maven + JDK 21 to compile and package the application.
# The target JAR is extracted into layers for optimal caching.
# ============================================================
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy dependency descriptor first — Docker will cache this layer
# and skip the slow mvn dependency:go-offline step on code-only changes.
COPY pom.xml .
COPY .mvn/ .mvn/
COPY mvnw .
RUN chmod +x mvnw && ./mvnw dependency:go-offline -q

# Copy sources and build (skip tests — they run against H2, not Postgres)
COPY src/ src/
RUN ./mvnw package -DskipTests -q

# Extract Spring Boot layered JAR for smaller final image layers
RUN java -Djarmode=layertools \
         -jar target/library-management-api-0.0.1-SNAPSHOT.jar extract


# ============================================================
# Stage 2 — Runtime
# Minimal JRE image; only the app layers are copied over.
# ============================================================
FROM eclipse-temurin:21-jre-alpine AS runtime

# Create a non-root user — never run as root in production
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

WORKDIR /app

# Copy layered JAR contents (order matters: least-changed layers first)
COPY --from=builder /build/dependencies/          ./
COPY --from=builder /build/spring-boot-loader/    ./
COPY --from=builder /build/snapshot-dependencies/ ./
COPY --from=builder /build/application/           ./

# Expose application port
EXPOSE 8080

# Health-check — polls the Spring Boot actuator liveness endpoint.
# Requires spring-boot-starter-actuator on the classpath; if not added,
# replace with a simple TCP check: CMD-SHELL nc -z localhost 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

# JVM flags:
#   -XX:+UseContainerSupport   — respect cgroup CPU/memory limits (default in JDK 11+)
#   -XX:MaxRAMPercentage=75.0  — use 75% of the container memory for the heap
#   -Djava.security.egd        — faster startup by using /dev/urandom for entropy
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "org.springframework.boot.loader.launch.JarLauncher"]