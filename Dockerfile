# ─── Stage 1: Build ──────────────────────────────────────────────────────────
# Uses the full Maven + JDK image only for compilation.
# The compiled artifact is then copied to a much smaller runtime image.
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /app

# Copy dependency descriptors first to leverage Docker layer caching.
# If pom.xml doesn't change, Maven dependencies are NOT re-downloaded on rebuild.
COPY pom.xml .
COPY .mvn .mvn
RUN mvn dependency:go-offline -q

# Now copy the rest of the source and build
COPY src ./src
RUN mvn package -DskipTests -q

# ─── Stage 2: Runtime ────────────────────────────────────────────────────────
# Lean JRE image — no compiler, no Maven, no source code.
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Non-root user — security best practice
RUN addgroup --system appgroup && adduser --system --ingroup appgroup appuser
USER appuser

# Copy only the fat JAR from the build stage
COPY --from=builder /app/target/aggregator-*.jar app.jar

# JVM tuning for containers: use G1GC, respect container memory limits
ENV JAVA_OPTS="-XX:+UseG1GC -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
