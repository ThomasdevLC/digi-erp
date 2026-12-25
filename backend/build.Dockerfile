# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY .mvn/ .mvn/
COPY pom.xml download-dependencies.sh ./
RUN --mount=type=cache,target=/root/.m2 ./download-dependencies.sh mvn

COPY src ./src

# Tests need Docker and run in the CI, the image only packages the application
RUN --mount=type=cache,target=/root/.m2 mvn -B clean package -DskipTests


FROM eclipse-temurin:21-jre-ubi9-minimal

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

CMD ["java","-jar","app.jar"]
