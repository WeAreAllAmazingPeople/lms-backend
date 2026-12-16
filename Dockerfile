# Self-contained image of the Spring Boot backend, used by .github/workflows/deploy-backend.yml.
# Build locally:  docker build -t lms-backend .
# Run locally:    docker run --rm -p 8080:8080 --env-file .env lms-backend

# 1. Build the jar (tests run in CI, not here)
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -q dependency:go-offline || true
COPY src/ src/
RUN ./mvnw -B -DskipTests package && cp target/*.jar app.jar

# 2. Run the jar on a small JRE image
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/app.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
