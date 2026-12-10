FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
RUN chmod +x mvnw && ./mvnw -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S opsflow && adduser -S opsflow -G opsflow
COPY --from=build /app/target/*.jar app.jar
RUN chown opsflow:opsflow app.jar

USER opsflow
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
  CMD wget -qO- http://localhost:8080/actuator/health/liveness | grep -q '"UP"' || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
