FROM eclipse-temurin:17-jre
WORKDIR /app

# Copy pre-built JAR from local target folder
COPY target/*.jar app.jar

# Expose port
EXPOSE 8082

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
