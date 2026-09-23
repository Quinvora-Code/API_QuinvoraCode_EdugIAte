FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

COPY src/ src/
RUN ./mvnw -B -ntp -DskipTests clean package && \
    mv target/*.jar target/app.jar

FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

RUN groupadd --system iecmcr && \
    useradd --system --gid iecmcr --home /app iecmcr && \
    mkdir -p /app/storage && \
    chown -R iecmcr:iecmcr /app

COPY --from=build --chown=iecmcr:iecmcr /build/target/app.jar /app/app.jar

USER iecmcr

ENV SPRING_PROFILES_ACTIVE=prod \
    STORAGE_ROOT=/app/storage \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Duser.timezone=America/Lima"

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
