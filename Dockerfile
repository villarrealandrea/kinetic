# Build on a machine with Maven + JDK 21:
#   mvn -DskipTests package
# Then:
#   docker build -t document-processing-system:1.0 .
#
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/document-processing-system-1.0.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
