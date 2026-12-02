// The web layer: controllers, request and response DTOs, error handling. Depends on core only,
// so it can't reach the database or JPA classes.
plugins {
	id("copperfjord.spring-library-conventions")
}

dependencies {
	implementation(project(":core"))
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	// Requires an API key on writes (SecurityConfiguration).
	implementation("org.springframework.boot:spring-boot-starter-security")
	// OpenAPI spec at /v3/api-docs and Swagger UI at /swagger-ui.html, generated from the controllers.
	implementation(libs.springdoc.openapi.webmvc.ui)

	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-security-test")
}
