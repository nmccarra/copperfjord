// Build conventions shared by every module: Java 25 (Corretto), formatting, Error Prone and JUnit.
import net.ltgt.gradle.errorprone.errorprone

plugins {
	java
	id("com.diffplug.spotless")
	id("net.ltgt.errorprone")
}

val libs = the<VersionCatalogsExtension>().named("libs")

group = "com.niallmccarra"
version = "0.0.1-SNAPSHOT"

java {
	toolchain {
		languageVersion = JavaLanguageVersion.of(25)
		vendor = JvmVendorSpec.AMAZON
	}
}

repositories {
	mavenCentral()
}

dependencies {
	errorprone(libs.findLibrary("errorprone-core").get())
	// Spring Boot's BOM pins test library versions in every module, including plain-Java ones.
	testImplementation(platform(libs.findLibrary("spring-boot-dependencies").get()))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testImplementation("org.assertj:assertj-core")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Formatting: `./gradlew spotlessApply` fixes it, `spotlessCheck` (part of `build`) fails on it.
spotless {
	java {
		target("src/**/*.java")
		googleJavaFormat(libs.findVersion("google-java-format").get().requiredVersion)
		removeUnusedImports()
		formatAnnotations()
	}
}

// Error Prone runs inside javac: ERROR-level bug patterns fail the compile.
tasks.withType<JavaCompile>().configureEach {
	options.errorprone {
		disableWarningsInGeneratedCode = true
	}
}

tasks.withType<Test>().configureEach {
	useJUnitPlatform()
}
