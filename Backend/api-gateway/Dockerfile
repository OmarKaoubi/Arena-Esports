# Image d'exécution : le jar est compilé avant (./mvnw package, voir README) puis copié sur un JRE 21 léger.
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 app
WORKDIR /app
COPY target/*-SNAPSHOT.jar app.jar
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
