## Multi-stage Dockerfile for OfferTrust Spring Boot application
# ---------- Build stage ----------
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /app
# Copy only the pom and download dependencies (cached layer)
COPY pom.xml .
RUN mvn -B dependency:go-offline
# Copy source code
COPY src ./src
# Run tests to ensure build integrity
RUN mvn -B clean test
# Package the application (skip tests as they already passed)
RUN mvn -B package -DskipTests

# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
# Copy the built jar from the builder stage
COPY --from=builder /app/target/*.jar app.jar
# Expose the port (Render provides the PORT env var)
EXPOSE 8080
# Ensure the app uses the PORT env variable; Spring Boot reads SERVER_PORT from env, which we map via application.yml
ENV PORT=${PORT:-8080}
# Run the application
ENTRYPOINT ["java","-jar","app.jar"]
