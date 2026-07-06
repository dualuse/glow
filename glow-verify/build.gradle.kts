plugins {
    id("java")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

val osName = System.getProperty("os.name")!!
val osArch = System.getProperty("os.arch")!!
val lwjglNatives = when {
    arrayOf("Linux", "SunOS", "Unix").any(osName::startsWith) -> "natives-linux${if (arrayOf("arm64", "aarch64", "armv8").any(osArch::startsWith)) "-arm64" else ""}"
    arrayOf("Mac OS X", "Darwin").any(osName::startsWith) -> "natives-macos${if (osArch.startsWith("aarch64")) "-arm64" else ""}"
    arrayOf("Windows").any(osName::startsWith) -> "natives-windows${if (osArch.contains("64")) if (osArch.startsWith("aarch64")) "-arm64" else "" else "natives-windows-x86"}"
    else -> throw Error("Unrecognized or unsupported platform. Please set \"lwjglNatives\" manually")
}

dependencies {
    implementation(project(":glow-core"))
    implementation(project(":glam-opengl-lwjgl"))

    implementation(platform(libs.lwjgl.bom))
    implementation(libs.lwjgl)
    implementation(libs.lwjgl.opengl)
    implementation(libs.lwjgl.glfw)
    runtimeOnly(variantOf(libs.lwjgl) { classifier(lwjglNatives) })
    runtimeOnly(variantOf(libs.lwjgl.opengl) { classifier(lwjglNatives) })
    runtimeOnly(variantOf(libs.lwjgl.glfw) { classifier(lwjglNatives) })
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
    if (osName.startsWith("Mac")) jvmArgs("-XstartOnFirstThread")
}