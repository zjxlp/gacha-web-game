FROM openjdk:21-slim
WORKDIR /app
COPY target/*.jar app.jar
COPY .env .env
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
