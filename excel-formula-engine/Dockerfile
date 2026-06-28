FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY ast-model/pom.xml ast-model/
COPY formula-lexer/pom.xml formula-lexer/
COPY formula-parser/pom.xml formula-parser/
COPY excel-parser/pom.xml excel-parser/
COPY evaluator/pom.xml evaluator/
COPY dependency-analyzer/pom.xml dependency-analyzer/
COPY error-engine/pom.xml error-engine/
COPY batch-validator/pom.xml batch-validator/
COPY api-server/pom.xml api-server/
RUN mvn dependency:go-offline -B

COPY . .
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/api-server/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
