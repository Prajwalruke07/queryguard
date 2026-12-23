FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY . .
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system app
USER app
COPY --from=build /app/target/queryguard-*.jar /app.jar
# Inside a container the app must listen on all interfaces; publish it to loopback only.
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app.jar"]
