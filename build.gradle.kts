// The Spring Boot application. Moves into the `app` module later in #55; shared conventions
// (toolchain, Spotless, Error Prone, JUnit) come from buildSrc.
plugins {
	id("copperfjord.java-conventions")
	alias(libs.plugins.spring.boot)
	alias(libs.plugins.spring.dependency.management)
}

dependencies {
	implementation(project(":core"))
	// JPA, Flyway, the migrations and the Postgres driver come from the persistence module.
	implementation(project(":persistence"))
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	// Starts compose.yaml's Postgres automatically on `./gradlew bootRun`.
	developmentOnly("org.springframework.boot:spring-boot-docker-compose")
	testImplementation(testFixtures(project(":persistence")))
	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation(libs.archunit.junit5)
}
