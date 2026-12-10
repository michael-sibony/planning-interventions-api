# syntax=docker/dockerfile:1

# --- Étape 1 : compilation (Gradle + JDK 21) ---------------------------------------------------
FROM gradle:8.14.8-jdk21 AS build

WORKDIR /workspace
COPY settings.gradle.kts build.gradle.kts gradle.properties ./
# Couche de dépendances mise en cache tant que les fichiers de build ne changent pas.
RUN gradle dependencies --no-daemon --quiet > /dev/null
COPY src ./src
RUN gradle bootJar --no-daemon --quiet \
 && java -Djarmode=tools -jar build/libs/application.jar extract --layers --destination build/extrait

# --- Étape 2 : exécution (JRE 21 seul, utilisateur non root) -----------------------------------
FROM eclipse-temurin:21-jre-alpine AS runtime

LABEL org.opencontainers.image.title="planning-interventions-api" \
      org.opencontainers.image.description="API de planification d'interventions de techniciens" \
      org.opencontainers.image.source="https://github.com/michael-sibony/planning-interventions-api" \
      org.opencontainers.image.licenses="MIT"

RUN addgroup -S -g 10001 app \
 && adduser -S -D -H -u 10001 -G app app

WORKDIR /app
# Couches Spring Boot : les dépendances, rarement modifiées, restent en cache.
COPY --from=build /workspace/build/extrait/dependencies/ ./
COPY --from=build /workspace/build/extrait/spring-boot-loader/ ./
COPY --from=build /workspace/build/extrait/snapshot-dependencies/ ./
COPY --from=build /workspace/build/extrait/application/ ./

USER 10001:10001
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=5 \
  CMD wget -qO /dev/null http://127.0.0.1:8080/actuator/health/liveness || exit 1

ENTRYPOINT ["java", "-jar", "application.jar"]
