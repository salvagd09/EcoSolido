
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /app

COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

COPY src ./src
COPY .mvn ./.mvn
COPY mvnw .
COPY mvnw.cmd .

RUN mvn -DskipTests package

# Se ejecuta con Java 25 (la misma versión que en local, donde la conexión SSL a Supabase funciona)
FROM eclipse-temurin:25-jre

WORKDIR /app

ENV PORT=8080
ENV SPRING_PROFILES_ACTIVE=prod
# Plan gratuito de Render (512 MB): que Java use como máximo el 75 % de la memoria
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"

COPY --from=builder /app/target/*.jar /app/app.jar

RUN mkdir -p /app/uploads/products /app/uploads/backups /app/certs
# Forzar la creación de un archivo vacío en caso de que tu código lo requiera al arrancar
RUN touch /app/certs/ca.pem
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]