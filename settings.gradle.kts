plugins {
	// Lets Gradle download the Java toolchain (Corretto 25) when it isn't installed locally.
	id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "copperfjord"

// Modules: the compiler enforces that dependencies point inwards (see #55).
include("core", "web", "persistence", "app")
