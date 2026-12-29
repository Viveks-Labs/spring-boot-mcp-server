FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --no-create-home app
COPY --from=build /build/target/mcp-task-server.jar app.jar
USER app
# The container must listen on all interfaces, so the app requires MCP_API_KEY to start.
ENV SERVER_ADDRESS=0.0.0.0
# The app user has no home folder, so keep the database in memory and leave the console off.
ENV SPRING_DATASOURCE_URL="jdbc:h2:mem:tasks;DB_CLOSE_DELAY=-1"
ENV H2_CONSOLE_ENABLED=false
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
