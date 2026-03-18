FROM gradle:8.12.1-jdk17 AS build
WORKDIR /workspace
COPY . .
RUN gradle :manager:bootJar --no-daemon

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/manager/build/libs/manager-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
