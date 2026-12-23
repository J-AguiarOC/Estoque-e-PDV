# syntax=docker/dockerfile:1

# ---------- build ----------
# versões fixas por digest (AUDITORIA #28): Maven 3.9.16 + Temurin 25; JRE 25.0.5.1
FROM maven:3.10.2-eclipse-temurin-27@sha256:f290c21ed5f807f94c4d9cb4bfd7d73fa2be3b3905ee508130352935eea0e23f AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# cache do repositório Maven entre builds (BuildKit)
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# ---------- runtime ----------
FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /app/target/estoque-os-*.jar app.jar
USER app
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=America/Sao_Paulo"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
