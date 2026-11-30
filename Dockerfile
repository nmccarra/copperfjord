# Build stage: compile the app and build the Spring Boot jar with the Gradle wrapper, on the same
# JDK as the Gradle toolchain (Corretto 25), so Gradle doesn't download another one.
FROM amazoncorretto:25 AS build
# The gradlew script needs xargs, which the minimal Amazon Linux image leaves out.
RUN dnf install -y findutils && dnf clean all
WORKDIR /workspace
# Build files first: downloading Gradle, compiling buildSrc and resolving dependencies is cached
# in this layer until a build file changes, so a code change skips it.
COPY gradlew settings.gradle.kts ./
COPY gradle/ gradle/
COPY buildSrc/ buildSrc/
COPY core/build.gradle.kts core/
COPY web/build.gradle.kts web/
COPY persistence/build.gradle.kts persistence/
COPY app/build.gradle.kts app/
RUN ./gradlew --no-daemon --console=plain \
    :core:dependencies :web:dependencies :persistence:dependencies :app:dependencies > /dev/null
# Then the source. Tests run in CI, not here.
COPY . .
RUN ./gradlew :app:bootJar --no-daemon --console=plain \
 && cp "$(ls app/build/libs/*.jar | grep -v -- '-plain.jar$')" application.jar
# Split the jar into layers, from least to most often changed, so a code change rebuilds only the
# small application layer and the dependencies layer comes from the cache.
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Runtime stage: a headless Corretto 25 with only the extracted application.
FROM amazoncorretto:25-al2023-headless
WORKDIR /app
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
# Run as an unprivileged user, not root.
USER 10001:10001
EXPOSE 8080
# Size the heap from the container's memory limit rather than the host's.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "application.jar"]
