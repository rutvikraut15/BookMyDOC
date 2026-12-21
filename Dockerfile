
# Stage 1: Build the Spring Boot application
FROM eclipse-temurin:17-jdk AS build

WORKDIR /app

# Copy project files
COPY . .

# Give Maven Wrapper execution permission
RUN chmod +x mvnw

# Build the application
RUN ./mvnw clean package -DskipTests

# Stage 2: Run the application
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copy the generated JAR
COPY --from=build /app/target/bookmydoc-1.0.0.jar app.jar

# Expose application port
EXPOSE 10000

# Start Spring Boot application
ENTRYPOINT ["java", "-jar", "app.jar"]
