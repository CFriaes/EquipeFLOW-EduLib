FROM maven:3.10-eclipse-temurin-17-alpine AS build
WORKDIR /build

COPY pom.xml ./
RUN mvn -B -ntp dependency:go-offline

COPY src/ ./src/
RUN mvn -B -ntp package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S edulib \
    && adduser -S -G edulib edulib \
    && mkdir -p /app/data \
    && chown edulib:edulib /app/data

ENV JAVA_TOOL_OPTIONS="-Xms256m -Xmx350m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError" \
    SPRING_H2_CONSOLE_ENABLED=false

COPY --from=build /build/target/*.jar /app/app.jar

USER edulib
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
