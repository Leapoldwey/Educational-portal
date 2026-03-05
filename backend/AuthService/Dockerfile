FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY AuthService/target/*.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]