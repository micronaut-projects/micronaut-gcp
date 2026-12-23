plugins {
    id("io.micronaut.build.internal.java-base")
    jacoco
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // the code coverage of micronaut-gcp-pubsub, which the root project aggregates: only the classes of the library,
    // as the application the reload harness compiles and changes at runtime is left as it is
    extensions.configure<JacocoTaskExtension> {
        includes = listOf("io.micronaut.gcp.*")
    }
}

dependencies {
    testImplementation(platform(mn.micronaut.core.bom))
    testImplementation(projects.micronautGcpPubsub)
    testImplementation(mnSerde.micronaut.serde.jackson)
    testImplementation(mn.micronaut.dev.tck)
    // the reload harness compiles the application under test with the processors on the test classpath
    testImplementation(mn.micronaut.inject.java)
    testImplementation(platform(mnTest.boms.testcontainers))
    testImplementation(libs.testcontainers)
    testImplementation(mnTest.junit.jupiter.api)
    testRuntimeOnly(mnTest.junit.jupiter.engine)
    testRuntimeOnly(mnTest.junit.platform.launcher)
    testRuntimeOnly(mnLogging.logback.classic)
}
