# Etapa 1: Construcción del JAR con Maven y Java 21
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Copiar wrapper y pom.xml primero para aprovechar la caché de capas de Docker
COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Copiar código fuente y empaquetar
COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# Etapa 2: Imagen ligera de ejecución
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Usuario sin privilegios para mayor seguridad
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /app/target/*.jar app.jar

# Render asigna el puerto dinámicamente en la variable PORT
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080

# Ajuste de memoria para el plan gratuito de Render (512 MB RAM)
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT:-8080} -jar app.jar"]
