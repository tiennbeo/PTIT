FROM maven:3.9.9-eclipse-temurin-11 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B -DskipTests package
FROM eclipse-temurin:11-jre-jammy
WORKDIR /app
RUN groupadd --system pims && useradd --system --gid pims pims
COPY --from=build /app/target/pims-api.war /app/app.war
RUN mkdir -p /data/attachments /app/logs && chown pims:pims /data/attachments /app/logs
USER pims
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.war"]
