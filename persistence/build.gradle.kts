// The persistence layer: JPA/JDBC implementations of core's repository interfaces, and the
// Flyway migrations. Depends on core only; the app depends on this module.
plugins {
	id("copperfjord.spring-library-conventions")
	`java-test-fixtures`
}

dependencies {
	implementation(project(":core"))
	implementation("org.springframework.boot:spring-boot-starter-data-jpa")
	implementation("org.springframework.boot:spring-boot-starter-flyway")
	implementation("org.flywaydb:flyway-database-postgresql")
	// In-process cache for metric statistics (see CachingMetricStatisticsRepository).
	implementation("com.github.ben-manes.caffeine:caffeine")
	runtimeOnly("org.postgresql:postgresql")

	testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
	testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")

	// Testcontainers Postgres, shared with the app's end-to-end tests as test fixtures.
	testFixturesImplementation(platform(libs.spring.boot.dependencies))
	testFixturesApi("org.springframework.boot:spring-boot-test")
	testFixturesApi("org.springframework.boot:spring-boot-testcontainers")
	testFixturesApi("org.testcontainers:testcontainers-postgresql")
}
