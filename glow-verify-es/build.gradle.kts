plugins {
    id("java")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

// Platform selection is shared with glow-demo/glow-verify and lives in the root build.
val lwjglNatives = rootProject.extra["lwjglNatives"] as String?

dependencies {
    implementation(project(":glow-core"))
    implementation(project(":glow-scenes"))        // the SAME showcase classes the desktop verifier renders
    implementation(project(":glam-opengles-lwjgl")) // ...over the ES provider instead

    implementation(platform(libs.lwjgl.bom))
    implementation(libs.lwjgl)
    implementation(libs.lwjgl.glfw)
    implementation(libs.lwjgl.opengles)
    if (lwjglNatives != null) {
        runtimeOnly(variantOf(libs.lwjgl) { classifier(lwjglNatives) })
        runtimeOnly(variantOf(libs.lwjgl.glfw) { classifier(lwjglNatives) })
        runtimeOnly(variantOf(libs.lwjgl.opengles) { classifier(lwjglNatives) })
    }
}

/**
 * The ES2 machine-check (release review B13/M14): the ES2-clean scenes on a REAL OpenGL ES 2.0
 * context. Needs EGL + libGLESv2 — Linux/Mesa territory (CI runs it under xvfb; macOS has no
 * native ES contexts, so this task is not part of any local default build).
 */
tasks.register<JavaExec>("verifyRenderingEs") {
    group = "verification"
    description = "Renders the ES2-clean scenes on a real OpenGL ES 2.0 context (EGL/Mesa) and probes pixels."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("io.github.dualuse.glow.verify.es.EsRenderVerifier")
}
