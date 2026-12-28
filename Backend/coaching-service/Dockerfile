# =========================================================
# Étape 1 : COMPILATION (image avec Maven + Java 21)
# =========================================================
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# On copie d'abord le pom.xml seul : Docker garde les dépendances en cache
COPY pom.xml .
RUN mvn -q dependency:go-offline

# Puis le code source, et on construit le jar (les tests ont déjà été lancés)
COPY src ./src
RUN mvn -q package -DskipTests

# =========================================================
# Étape 2 : EXÉCUTION (image légère : seulement Java 21)
# =========================================================
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8084
ENTRYPOINT ["java", "-jar", "app.jar"]