plugins {
    id("java")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

// Platform selection is shared with glow-demo and lives in the root build.
val lwjglNatives = rootProject.extra["lwjglNatives"] as String?
val isMacOs = rootProject.extra["isMacOs"] as Boolean

dependencies {
    implementation(project(":glow-core"))
    implementation(project(":glow-scenes"))     // the REAL showcase classes render under the probes (B13)
    implementation(project(":glam-opengl-lwjgl"))

    implementation(platform(libs.lwjgl.bom))
    implementation(libs.lwjgl)
    implementation(libs.lwjgl.opengl)
    implementation(libs.lwjgl.glfw)
    if (lwjglNatives != null) {
        runtimeOnly(variantOf(libs.lwjgl) { classifier(lwjglNatives) })
        runtimeOnly(variantOf(libs.lwjgl.opengl) { classifier(lwjglNatives) })
        runtimeOnly(variantOf(libs.lwjgl.glfw) { classifier(lwjglNatives) })
    }
}

/**
 * End-to-end rendering verification with a real (hidden) GL context and analytical pixel probes.
 * Runs headed on a desktop, or headless under `xvfb-run` on Linux CI (Mesa/llvmpipe).
 * macOS requires GLFW on the process main thread, hence a JavaExec main() instead of JUnit.
 */
tasks.register<JavaExec>("verifyRendering") {
    group = "verification"
    description = "Creates a hidden GL context, renders Glow scenes, and probes pixels."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("io.github.dualuse.glow.verify.RenderVerifier")
    if (isMacOs) jvmArgs("-XstartOnFirstThread")
}