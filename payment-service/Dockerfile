# Build from the repository root, because the module needs the parent pom.xml:
#   docker build -f payment-service/Dockerfile .

# Stage 1: build the jar with Maven and a full JDK.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY . .
# The cache mount keeps downloaded libraries between builds.
# "locked" lets only one build use it at a time, so parallel builds cannot damage it.
RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    mvn -B -pl payment-service -am package -DskipTests

# Stage 2: the final image has only the Java 21 runtime and the jar.
FROM eclipse-temurin:21-jre-alpine
RUN adduser -D app
USER app
COPY --from=build /src/payment-service/target/*.jar /app.jar
EXPOSE 8083
# Java may use half of the container memory for its heap. The rest is for Java itself.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-jar", "/app.jar"]
