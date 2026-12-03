# Build : image JDK complète, utilisée uniquement pour compiler
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Copie du pom et du wrapper seuls
# Les dépendances sont mises en cache et ne sont retéléchargées que si le pom change
COPY pom.xml mvnw ./
COPY .mvn .mvn

# Le bit d'exécution peut être perdu selon l'OS
RUN chmod +x mvnw
RUN ./mvnw -B dependency:go-offline

# Le code source est copié en dernier : le modifier n'invalide pas le cache des dépendances
COPY src src

# Tests exécutés séparément (ils nécessitent une base MongoDB)
RUN ./mvnw -B clean package -DskipTests

# Runtime : JRE seule, image finale plus légère sans les outils de build
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# Exécution sans les droits root
USER 1001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]