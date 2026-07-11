# Multi-stage build for reactive Petstore
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*
COPY --from=build /src/target/petstore-service-*.jar /app/app.jar
EXPOSE 9099
ENV SERVER_PORT=9099 \
    SPRING_MONGODB_URI=mongodb://mongodb:27017/petstore
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
