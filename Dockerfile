FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw -B -q dependency:go-offline
COPY src src
# Os testes rodam no CI.
RUN ./mvnw -B -q -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system defulo && mkdir storage && chown defulo storage
COPY --from=build /app/target/api-*.jar api.jar
USER defulo
# Cabe em 512 MB e sobe mais rápido com pouca CPU.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Duser.timezone=UTC"
EXPOSE 8080
CMD ["java", "-jar", "api.jar"]
