# syntax=docker/dockerfile:1
# Layered runtime image for Spring Boot 3.4.
# https://docs.spring.io/spring-boot/3.4/reference/packaging/container-images/dockerfiles.html

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY --chmod=755 mvnw ./
# Keep the Maven distribution in a verified image layer, separate from the dependency cache.
RUN ./mvnw -B --version
COPY pom.xml ./
COPY src ./src
RUN --mount=type=cache,id=unipass-maven-repository,target=/root/.m2/repository,sharing=locked \
    ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre AS extract
WORKDIR /builder
COPY --from=build /src/target/unipass-*.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

FROM eclipse-temurin:21-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 1001 unipass \
    && useradd --system --uid 1001 --gid 1001 --home-dir /application --no-create-home unipass
WORKDIR /application
COPY --from=extract --chown=1001:1001 /builder/extracted/dependencies/ ./
COPY --from=extract --chown=1001:1001 /builder/extracted/spring-boot-loader/ ./
COPY --from=extract --chown=1001:1001 /builder/extracted/snapshot-dependencies/ ./
COPY --from=extract --chown=1001:1001 /builder/extracted/application/ ./
USER 1001
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=12 \
    CMD curl -fsS http://127.0.0.1:8080/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "application.jar"]
