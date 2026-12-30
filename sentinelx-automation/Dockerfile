FROM maven:3.9-eclipse-temurin-21
WORKDIR /automation
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
ENTRYPOINT ["mvn", "-B", "clean", "verify"]
