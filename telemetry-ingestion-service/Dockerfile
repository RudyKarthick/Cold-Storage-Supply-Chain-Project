FROM eclipse-temurin:21-jre-jammy

RUN groupadd --system cco && useradd --system --gid cco cco
USER cco

WORKDIR /app
COPY target/telemetry-ingestion-service-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-Dspring.threads.virtual.enabled=true", "-jar", "app.jar"]
