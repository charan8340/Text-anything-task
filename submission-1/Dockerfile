# stage 1: build
FROM maven:3.9.4-eclipse-temurin-17 AS build
WORKDIR /workspace
# copy pom and sources
COPY pom.xml .
COPY src ./src
# build fat jar
RUN mvn -B -DskipTests package

# stage 2: runtime
FROM eclipse-temurin:17-jre
WORKDIR /app
# copy jar from build stage (assumes spring-boot repackage produced app.jar)
COPY --from=build /workspace/target/*.jar app.jar

# runtime env defaults (can be overridden in docker-compose)
ENV SPRING_REDIS_HOST=redis
ENV SPRING_REDIS_PORT=6379
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
