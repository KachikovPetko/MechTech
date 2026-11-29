# ---------- 1. билд ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# първо само pom-а, за да се кешират зависимостите между билдовете
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src/ src/
# тестовете се пускат локално/в CI (Testcontainers иска Docker), тук само пакетираме
RUN ./mvnw -B -q package -DskipTests

# ---------- 2. изпълнение ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --create-home mechtech
COPY --from=build /app/target/mechtech.jar app.jar
RUN mkdir -p /app/logs && chown -R mechtech /app
USER mechtech

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
