FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY pom.xml mvnw ./
COPY .mvn .mvn
RUN ./mvnw -B -q dependency:go-offline
COPY src src
# Os testes rodam no CI.
RUN ./mvnw -B -q -Dmaven.test.skip=true package

# Separa as bibliotecas do código e grava as classes já carregadas (CDS): a JVM
# liga com bem menos CPU. A gravação sobe o contexto sem banco e encerra.
FROM eclipse-temurin:17-jre AS cds
WORKDIR /app
COPY --from=build /app/target/api-*.jar /tmp/api.jar
RUN java -Djarmode=tools -jar /tmp/api.jar extract --destination .
RUN java -XX:ArchiveClassesAtExit=api.jsa -XX:+UseSerialGC -Dspring.context.exit=onRefresh \
    -Dspring.flyway.enabled=false -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
    -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
    -Dspring.datasource.url=jdbc:postgresql://localhost/nenhum -Dspring.datasource.username=x \
    -Dspring.datasource.password=x -Dapi.security.token.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA= \
    -jar api.jar

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system defulo && mkdir storage && chown defulo storage
COPY --from=cds /app .
USER defulo
# Cabe em 512 MB e sobe mais rápido com pouca CPU.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:SharedArchiveFile=api.jsa -Duser.timezone=UTC"
EXPOSE 8080
CMD ["java", "-jar", "api.jar"]
