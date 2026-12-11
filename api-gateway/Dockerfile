# ---------- Étape 1 : compilation avec Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Le cache ~/.m2 est conservé entre les builds (les dépendances ne sont téléchargées qu'une fois).
# On réessaie jusqu'à 3 fois si la connexion coupe pendant un téléchargement.
RUN --mount=type=cache,target=/root/.m2 \
    for i in 1 2 3; do mvn -B -q -DskipTests package && exit 0; echo "Nouvel essai ($i)..."; done; exit 1

# ---------- Étape 2 : image d'exécution légère (JRE seulement) ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
