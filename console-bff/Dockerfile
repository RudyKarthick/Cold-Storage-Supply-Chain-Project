FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/console-bff-*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
