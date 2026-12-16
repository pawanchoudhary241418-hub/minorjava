FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/udyamsetu-backend-0.1.0.jar /app/app.jar
ENV SERVER_ADDRESS=0.0.0.0
ENV UDYAM_SERVE_FRONTEND=false
CMD ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
