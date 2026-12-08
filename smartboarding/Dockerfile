FROM eclipse-temurin:17-jdk-jammy AS build

WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw

COPY src/ src/
RUN ./mvnw -B -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-noble AS runtime

RUN groupadd --system --gid 10001 app \
    && useradd --system --uid 10001 --gid app --home-dir /app --shell /usr/sbin/nologin app

WORKDIR /app
COPY --from=build --chown=10001:10001 /workspace/target/smartboarding-0.0.1-SNAPSHOT.jar /app/app.jar

ENV SERVER_PORT=8081 \
    SERVER_ADDRESS=0.0.0.0 \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

USER 10001:10001
EXPOSE 8081

HEALTHCHECK --interval=30s --timeout=8s --start-period=90s --retries=5 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8081 || exit 1; printf "GET /api/properties HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n" >&3 || exit 1; IFS= read -r status <&3 || exit 1; case "$status" in *" 200 "*) exit 0 ;; *) exit 1 ;; esac'

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
