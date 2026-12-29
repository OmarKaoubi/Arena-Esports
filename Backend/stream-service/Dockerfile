# Étape 1 : compilation. Le cache Maven est conservé entre deux constructions et partagé par tous les microservices.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -q -DskipTests package

# Étape 2 : exécution, avec un simple JRE et un utilisateur sans privilège.
FROM eclipse-temurin:17-jre
RUN useradd --system --uid 1001 app && mkdir -p /data/replays && chown -R app /data
WORKDIR /app
COPY --from=build /src/target/*.jar app.jar
USER app
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
