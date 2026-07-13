plugins {
    id("java-library")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    // The recorder implements the same contract surface as every provider.
    api(project(":glam-constants"))

    // This module's tests ARE glow-core's behavior suite: with the recording GLMethods as the one
    // runtime provider, they assert exact GL call sequences (streaming resumption, capture-once,
    // failure cleanup) that glow-core's own glam-api-backed tests cannot see.
    testImplementation(project(":glow-core"))
    testImplementation(libs.junit)
}
