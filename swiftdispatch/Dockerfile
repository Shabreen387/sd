# One multi-stage Dockerfile for every Spring Boot module: build with --build-arg MODULE=<module>.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
# Resolve dependencies first so they are cached across modules and code changes.
COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/
COPY api-gateway/pom.xml api-gateway/
COPY auth-service/pom.xml auth-service/
COPY shipment-service/pom.xml shipment-service/
COPY tracking-service/pom.xml tracking-service/
COPY notification-service/pom.xml notification-service/
RUN mvn -q -B dependency:go-offline -DexcludeReactor=true || true
COPY . .
ARG MODULE
RUN mvn -q -B -pl ${MODULE} -am package -DskipTests

FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /app
RUN useradd --system --uid 1001 app
COPY --from=build /src/${MODULE}/target/app.jar app.jar
USER app
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
