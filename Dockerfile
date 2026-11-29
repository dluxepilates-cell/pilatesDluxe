# CHANGE: multi-stage build so Render (or any host) can build + run the backend without Maven/JDK preinstalled
# CHANGE: lives at the repo ROOT with backend/ paths baked into the COPY lines - Render's default
# dockerfile path is ./Dockerfile, and a root placement removes any dockerfilePath configuration risk
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml .
# CHANGE: dependency layer cached separately from source for faster rebuilds
RUN mvn -q dependency:go-offline
COPY backend/src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# CHANGE: JVM pinned to server container memory (Render free tier = 512MB)
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
