FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src src
RUN mvn -B -ntp package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home trackflow
COPY --from=build /build/target/*.jar app.jar
USER trackflow
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]
