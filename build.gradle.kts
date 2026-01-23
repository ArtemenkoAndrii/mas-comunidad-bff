plugins {
    kotlin("jvm") version "2.2.20"
    kotlin("plugin.allopen") version "2.2.20"
    id("io.quarkus")
}

repositories {
    mavenCentral()
    mavenLocal()
}

val quarkusPlatformGroupId: String by project
val quarkusPlatformArtifactId: String by project
val quarkusPlatformVersion: String by project

dependencies {
    // --- BOMs ---
    implementation(enforcedPlatform("${quarkusPlatformGroupId}:${quarkusPlatformArtifactId}:${quarkusPlatformVersion}"))
    implementation(platform("io.quarkiverse.googlecloudservices:quarkus-google-cloud-services-bom:2.18.0"))

    // --- Quarkus extensions ---
    implementation("io.quarkus:quarkus-arc")
    implementation("io.quarkus:quarkus-container-image-docker")
    implementation("io.quarkus:quarkus-kotlin")
    implementation("io.quarkus:quarkus-rest")
    implementation("io.quarkus:quarkus-rest-jackson")
    implementation("io.quarkus:quarkus-hibernate-validator")
    implementation("io.quarkus:quarkus-security")
    implementation("io.quarkus:quarkus-smallrye-openapi")
    implementation("io.quarkus:quarkus-logging-json")

    // --- Smallrye ---
    implementation("io.smallrye.reactive:mutiny-kotlin")

    // --- Google Cloud ---
    implementation("io.quarkiverse.googlecloudservices:quarkus-google-cloud-firestore")
    implementation("io.quarkiverse.googlecloudservices:quarkus-google-cloud-firebase-admin")
    implementation("io.quarkiverse.googlecloudservices:quarkus-google-cloud-storage")
    implementation("io.quarkiverse.googlecloudservices:quarkus-google-cloud-pubsub")

    // --- Kotlin / Coroutines ---
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlin:kotlin-metadata-jvm:2.2.0")

    // --- JsonNullable support ---
    implementation("org.openapitools:jackson-databind-nullable:0.2.6")

    // --- Jackson support ---
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")

    // --- Token verification ---
    implementation("com.nimbusds:nimbus-jose-jwt:9.37")

    compileOnly("com.google.auto.service:auto-service-annotations:1.1.1")

    // --- Tests ---
    testImplementation("io.quarkus:quarkus-junit5")
    testImplementation("io.rest-assured:rest-assured")
    testImplementation("io.quarkiverse.mockk:quarkus-junit5-mockk:3.1.0")
}

group = "com.mashome"
version = "1.0.0-SNAPSHOT"

java {
    sourceCompatibility = JavaVersion.VERSION_24
    targetCompatibility = JavaVersion.VERSION_24
}

tasks.withType<Test> {
    systemProperty("java.util.logging.manager", "org.jboss.logmanager.LogManager")
}

allOpen {
    annotation("jakarta.ws.rs.Path")
    annotation("jakarta.enterprise.context.ApplicationScoped")
    annotation("jakarta.persistence.Entity")
    annotation("io.quarkus.test.junit.QuarkusTest")
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_24
        javaParameters = true
    }
}
