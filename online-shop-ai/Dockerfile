FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app
COPY online-shop-ai/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY online-shop-ai/src ./src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21.0.8_9-jre
WORKDIR /app
COPY --from=build /app/target/online-shop-ai-*.jar app.jar
COPY online-shop-docs/knowledge ./knowledge
ENV KNOWLEDGE_DIR=/app/knowledge
ENV ONNX_CACHE_DIR=/app/onnx-cache
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
