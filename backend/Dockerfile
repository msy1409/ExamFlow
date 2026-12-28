# syntax=docker/dockerfile:1.7
FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml pom.xml
COPY backend/pom.xml backend/pom.xml
COPY docker/maven-settings.xml docker/maven-settings.xml
COPY backend/src backend/src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -s docker/maven-settings.xml -pl backend -am -DskipTests package

FROM eclipse-temurin:21.0.8_9-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system examflow \
    && useradd --system --gid examflow --home-dir /app examflow
WORKDIR /app
COPY --from=build /workspace/backend/target/examflow-backend-1.0.0.jar /app/examflow.jar
COPY database/migrations /migrations
RUN chown -R examflow:examflow /app /migrations
USER examflow
EXPOSE 8080
ENV EXAMFLOW_MIGRATIONS_DIR=filesystem:/migrations
HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
  CMD curl -fsS http://127.0.0.1:8080/actuator/health || exit 1
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75.0","-jar","/app/examflow.jar"]

