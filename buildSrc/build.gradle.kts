plugins {
	`kotlin-dsl`
}

repositories {
	gradlePluginPortal()
}

dependencies {
	// Gradle plugins that the convention plugins apply.
	implementation(libs.spotless.gradle.plugin)
	implementation(libs.errorprone.gradle.plugin)
}
