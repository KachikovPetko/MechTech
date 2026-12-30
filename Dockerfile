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
COPY --from=build /app/target/mechtech.jar mechtech.jar
# разархивиран jar + готов архив на класовете (CDS) - приложението тръгва около два пъти по-бързо.
# Пробното стартиране спира преди връзка с базата, затова тук няма нужда от нея.
RUN java -Djarmode=tools -jar mechtech.jar extract --destination app && rm mechtech.jar \
    && java -XX:ArchiveClassesAtExit=app/app.jsa -XX:+UseSerialGC -Dspring.context.exit=onRefresh -jar app/mechtech.jar \
        --spring.flyway.enabled=false --spring.jpa.hibernate.ddl-auto=none \
        --spring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
        --spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
    && test -s app/app.jsa && rm -rf logs
RUN mkdir -p /app/logs && chown -R mechtech /app
USER mechtech

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java -XX:SharedArchiveFile=app/app.jsa $JAVA_OPTS -jar app/mechtech.jar"]
