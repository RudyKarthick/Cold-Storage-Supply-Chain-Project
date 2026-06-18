FROM eclipse-temurin:21-jre-jammy
ARG JAR_FILE=target/tms-integration-service-0.1.0-SNAPSHOT.jar
WORKDIR /app
COPY ${JAR_FILE} app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
