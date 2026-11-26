# syntax=docker/dockerfile:1
# API do WEG Selection (Spring Boot, Java 21).

# Estágio 1: build do JAR com Maven.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Dependências primeiro, em camada separada: mudar só o código não baixa tudo de novo.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q clean package -DskipTests

# Estágio 2: execução leve com JRE.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Fotos de perfil (app.uploads.dir = uploads, relativo ao WORKDIR); o compose monta um volume aqui.
RUN mkdir -p /app/uploads
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
