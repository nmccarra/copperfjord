// Conventions for modules that use Spring but aren't the runnable application (web, persistence):
// the shared Java conventions plus Spring Boot's BOM for dependency versions.
plugins {
	id("copperfjord.java-conventions")
}

val libs = the<VersionCatalogsExtension>().named("libs")

dependencies {
	implementation(platform(libs.findLibrary("spring-boot-dependencies").get()))
}
