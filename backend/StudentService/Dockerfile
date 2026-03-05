FROM maven:3.9.9-eclipse-temurin-21 as build
WORKDIR /build
COPY pom.xml .
COPY core/ core/
COPY StudentService/ StudentService/
RUN mvn -B -f core/pom.xml install
RUN mvn -B -f StudentService/pom.xml clean package -DskipTests

FROM eclipse-temurin:21-jre-jammy as builder
WORKDIR /app
COPY --from=build /build/StudentService/target/*.jar student.jar
RUN java -Djarmode=layertools -jar student.jar extract

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=builder /app/dependencies/ ./
COPY --from=builder /app/spring-boot-loader/ ./
COPY --from=builder /app/snapshot-dependencies/ ./
COPY --from=builder /app/application/ ./
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
