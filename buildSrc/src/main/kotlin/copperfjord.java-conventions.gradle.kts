// Build conventions shared by every module: Java 25 (Corretto), formatting, Error Prone, JUnit and JaCoCo coverage.
import net.ltgt.gradle.errorprone.errorprone

plugins {
	java
	id("com.diffplug.spotless")
	id("net.ltgt.errorprone")
	jacoco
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

tasks.withType<JavaCompile>().configureEach {
	// Keep parameter names in class files, so Spring can bind @PathVariable/@RequestParam by name.
	// Spring Boot's plugin adds this only to the module it's applied to (app), not to web.
	options.compilerArgs.add("-parameters")
	// Error Prone runs inside javac: ERROR-level bug patterns fail the compile.
	options.errorprone {
		disableWarningsInGeneratedCode = true
	}
}

tasks.withType<Test>().configureEach {
	useJUnitPlatform()
}

// Coverage: each module's own tests must cover at least 70% of its lines. `check` (part of
// `build`) fails below that. Raise the minimum once the code settles.
// Configuration classes are excluded: they're wiring, exercised by every Spring test.
val coverageExclusions = listOf("**/config/**", "**/*Application.class")

tasks.jacocoTestReport {
	dependsOn(tasks.test)
	reports {
		xml.required = true // read by the CI coverage comment
		html.required = true
	}
	classDirectories.setFrom(classDirectories.files.map { fileTree(it) { exclude(coverageExclusions) } })
}

tasks.jacocoTestCoverageVerification {
	dependsOn(tasks.test)
	classDirectories.setFrom(classDirectories.files.map { fileTree(it) { exclude(coverageExclusions) } })
	violationRules {
		rule {
			limit {
				counter = "LINE"
				minimum = "0.70".toBigDecimal()
			}
		}
	}
}

tasks.test {
	finalizedBy(tasks.jacocoTestReport)
}

tasks.check {
	dependsOn(tasks.jacocoTestCoverageVerification)
}
