FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
ARG SERVICE
COPY . .
RUN mvn -B -pl services/${SERVICE} -am package -DskipTests && cp services/${SERVICE}/target/${SERVICE}-0.1.0-SNAPSHOT.jar /app.jar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app.jar app.jar
USER 10001:10001
ENTRYPOINT ["java","-jar","app.jar"]
