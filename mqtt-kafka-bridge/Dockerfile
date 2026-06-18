FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY target/mqtt-kafka-bridge-*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
