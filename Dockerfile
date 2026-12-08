# syntax=docker/dockerfile:1
# =============================================================================
# API do WEG Selection (Spring Boot 4, Java 21) - imagem de produção.
#
#   docker build -t miguelsebastiana/weg-backend:latest .
#
# 1. build:   compila com Maven + JDK 21 e separa o JAR em camadas.
# 2. runtime: só o JRE 21, usuário sem privilégios, memória da JVM ajustada ao
#             limite do container e healthcheck pelo Actuator.
# Nenhum segredo entra na imagem: banco, JWT_SECRET e e-mail chegam por variável
# de ambiente na hora de rodar (docker run --env-file / docker compose).
# =============================================================================

# ---------------------------------------------------------------- 1. Build
FROM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /build

# Dependências primeiro, em camada separada: mudar só o código não baixa tudo de novo.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
# Gera o JAR (os testes rodam no CI, não no build da imagem) e separa ele nas camadas
# do Spring Boot: dependências, loader e código. As dependências quase nunca mudam,
# então o Docker reaproveita essa camada e a imagem nova só leva o código alterado.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q clean package -DskipTests \
    && cp target/*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --destination extraido

# ---------------------------------------------------------------- 2. Runtime
FROM eclipse-temurin:21-jre AS runtime

# Usuário e grupo próprios, sem privilégios de administrador (não roda como root).
RUN groupadd --system --gid 1001 weg \
    && useradd --system --uid 1001 --gid weg --no-create-home --shell /usr/sbin/nologin weg

WORKDIR /app

# Camadas da menos para a mais alterada (melhor aproveitamento de cache).
COPY --from=build --chown=weg:weg /build/extraido/dependencies/ ./
COPY --from=build --chown=weg:weg /build/extraido/spring-boot-loader/ ./
COPY --from=build --chown=weg:weg /build/extraido/snapshot-dependencies/ ./
COPY --from=build --chown=weg:weg /build/extraido/application/ ./

# Fotos de perfil (app.uploads.dir = uploads, relativo ao WORKDIR). Pertence ao usuário
# da aplicação para ele conseguir gravar; em produção, monte um volume aqui.
RUN mkdir -p /app/uploads && chown weg:weg /app/uploads

# - MaxRAMPercentage: a JVM usa até 75% da memória limite do container (cgroups),
#   em vez de calcular pela memória da máquina inteira.
# - ExitOnOutOfMemoryError: sem memória, o processo termina e o Docker reinicia o
#   container, em vez de ficar de pé respondendo errado.
# Dá para trocar sem rebuild: docker run -e JAVA_TOOL_OPTIONS="..."
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError" \
    SERVER_PORT=8080

USER weg
EXPOSE 8080

# O Docker marca o container como healthy só quando a API e o banco respondem.
HEALTHCHECK --interval=15s --timeout=5s --start-period=120s --retries=6 \
    CMD curl -fsS "http://localhost:${SERVER_PORT}/actuator/health" > /dev/null || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
