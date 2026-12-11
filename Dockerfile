# syntax=docker/dockerfile:1

# Build stage (Java 21 + Maven wrapper)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
COPY mvnw mvnw.cmd ./
COPY .mvn ./.mvn
RUN mvn -B -q package -DskipTests

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S coworkhub && adduser -S coworkhub -G coworkhub
COPY --from=build /app/target/*.jar app.jar
USER coworkhub
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
