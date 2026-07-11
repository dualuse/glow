plugins {
    id("java-library")
}
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    // The common base of every glam-* provider: canonical GLConstants/GLErrors.
    api(project(":glam-constants"))

    implementation(platform(libs.lwjgl.bom))

    implementation("org.lwjgl", "lwjgl")
    implementation("org.lwjgl", "lwjgl-opengles")

    testImplementation(libs.junit)
}