plugins {
    id("org.springframework.boot") version "3.3.5"
    id("io.spring.dependency-management") version "1.1.6"
    kotlin("jvm")
    kotlin("plugin.spring") version "2.0.21"
}

group = "com.example.habtrix"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    // NOTE: Do not pin io.grpc:grpc-bom here. Firebase Admin pulls its own gRPC version
    // and forcing 1.66.0 removes io.grpc.InternalGlobalInterceptors, which makes
    // Firestore fail to start with NoClassDefFoundError: io/grpc/InternalGlobalInterceptors.

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-websocket")

    implementation("org.jetbrains.kotlin:kotlin-reflect")
    // Bez neho Jackson nevie vytvoriť Kotlin DTO s jedným poľom (CreateLobbyRequest, JoinLobbyRequest, ...).
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")

    // JWT (JJWT)
    implementation("io.jsonwebtoken:jjwt-api:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-impl:0.12.6")
    runtimeOnly("io.jsonwebtoken:jjwt-jackson:0.12.6")

    // Google API Client for OAuth2 Token Verification
    implementation("com.google.api-client:google-api-client:2.7.0")

    // Firebase Admin SDK (Firestore & FCM Push Notifications)
    implementation("com.google.firebase:firebase-admin:9.12.0")

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.security:spring-security-test")
}

tasks.withType<Test> {
    useJUnitPlatform()
}
