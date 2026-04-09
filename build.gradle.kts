plugins {
    id("io.micronaut.application") version "4.4.4"
    id("io.micronaut.aot")        version "4.4.4"
}

version = "1.0.0-SNAPSHOT"
group   = "com.hdsdigital.pricing"

java {
    sourceCompatibility = JavaVersion.toVersion("25")
    targetCompatibility = JavaVersion.toVersion("25")
}

repositories {
    mavenCentral()
}

micronaut {
    version("4.7.3")
    runtime("netty")
    testRuntime("junit5")

    processing {
        incremental(true)
        annotations("com.hdsdigital.pricing.bff.*")
    }

    aot {
        optimizeServiceLoading.set(false)
        convertYamlToJava.set(false)
        precomputeOperations.set(true)
        cacheEnvironment.set(true)
        optimizeClassLoading.set(true)
        deduceEnvironment.set(true)
        optimizeNetty.set(true)
    }
}

dependencies {
    // ── Micronaut core ────────────────────────────────────────────────────────
    implementation("io.micronaut:micronaut-http-server-netty")
    implementation("io.micronaut:micronaut-http-client")
    implementation("io.micronaut:micronaut-inject")
    implementation("io.micronaut:micronaut-runtime")
    implementation("io.micronaut.validation:micronaut-validation")

    // ── Management / Health indicators ────────────────────────────────────────
    implementation("io.micronaut:micronaut-management")

    // ── Micronaut Security + OIDC (PRI-3134 / PRI-3135 / PRI-3136) ──────────
    implementation("io.micronaut.security:micronaut-security")
    implementation("io.micronaut.security:micronaut-security-oauth2")
    implementation("io.micronaut.security:micronaut-security-jwt")
    implementation("io.micronaut.session:micronaut-session")

    // ── MSAL4J OBO token exchange (PRI-3137) ──────────────────────────────────
    implementation("com.microsoft.azure:msal4j:1.17.1")

    // ── Serialisation ─────────────────────────────────────────────────────────
    implementation("io.micronaut.serde:micronaut-serde-jackson")

    // ── Logging ───────────────────────────────────────────────────────────────
    runtimeOnly("ch.qos.logback:logback-classic")

    // ── Annotation processors ─────────────────────────────────────────────────
    annotationProcessor("io.micronaut:micronaut-inject-java")
    annotationProcessor("io.micronaut.serde:micronaut-serde-processor")
    annotationProcessor("io.micronaut.security:micronaut-security-annotations")
    annotationProcessor("io.micronaut.validation:micronaut-validation-processor")

    // ── Test ──────────────────────────────────────────────────────────────────
    testImplementation("io.micronaut.test:micronaut-test-junit5")
    testImplementation("org.junit.jupiter:junit-jupiter-api")
    testImplementation("org.junit.jupiter:junit-jupiter-engine")
    testImplementation("org.mockito:mockito-core:5.12.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("com.hdsdigital.pricing.bff.Application")
}

// Java 25: enable preview + retain param names for Micronaut DI
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("--enable-preview", "-parameters"))
}

// Pass --enable-preview at runtime for tests and app execution
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    jvmArgs("--enable-preview")
}

tasks.withType<JavaExec>().configureEach {
    jvmArgs("--enable-preview")
}
