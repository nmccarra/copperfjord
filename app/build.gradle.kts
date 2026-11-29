// The runnable Spring Boot application: main class, wiring (config) and end-to-end tests.
// web and persistence are runtime-only: Spring finds their beans by scanning, so the app's own
// code can't reach controllers or persistence classes even by accident.
plugins {
	id("copperfjord.java-conventions")
	alias(libs.plugins.spring.boot)
	alias(libs.plugins.spring.dependency.management)
}

dependencies {
	implementation(project(":core"))
	runtimeOnly(project(":web"))
	runtimeOnly(project(":persistence"))
	implementation("org.springframework.boot:spring-boot-starter")
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	// Starts compose.yaml's Postgres automatically on `./gradlew bootRun`.
	developmentOnly("org.springframework.boot:spring-boot-docker-compose")

	testImplementation(testFixtures(project(":persistence")))
	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework:spring-jdbc")
}

// Run from the repository root, where compose.yaml lives.
tasks.bootRun {
	workingDir = rootDir
}
