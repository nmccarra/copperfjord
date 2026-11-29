import net.ltgt.gradle.errorprone.errorprone

plugins {
	java
	id("org.springframework.boot") version "4.2.0"
	id("io.spring.dependency-management") version "1.1.7"
	id("com.diffplug.spotless") version "8.12.0"
	id("net.ltgt.errorprone") version "5.2.0"
}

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
	implementation("org.springframework.boot:spring-boot-starter-actuator")
	implementation("org.springframework.boot:spring-boot-starter-validation")
	implementation("org.springframework.boot:spring-boot-starter-webmvc")
	testImplementation("org.springframework.boot:spring-boot-starter-actuator-test")
	testImplementation("org.springframework.boot:spring-boot-starter-validation-test")
	testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
	errorprone("com.google.errorprone:error_prone_core:2.53.0")
}

// Formatting: `./gradlew spotlessApply` fixes it, `spotlessCheck` (part of `build`) fails on it.
spotless {
	java {
		target("src/**/*.java")
		googleJavaFormat("2.0.0")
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

tasks.withType<Test> {
	useJUnitPlatform()
}
