FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY target/api-gateway-*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
