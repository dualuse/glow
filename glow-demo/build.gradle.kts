plugins {
    id("java")
}



val osName = System.getProperty("os.name")!!
val osArch = System.getProperty("os.arch")!!
val lwjglNatives = when {
    arrayOf("Linux", "SunOS", "Unix").any( osName::startsWith ) ->  "natives-linux${if (arrayOf("arm64", "aarch64","armv8").any ( osArch::startsWith )) "-arm64" else ""}"
    arrayOf("Mac OS X", "Darwin").any( osName::startsWith ) -> "natives-macos${if (osArch.startsWith("aarch64")) "-arm64" else ""}"
    arrayOf("Windows").any( osName::startsWith ) -> "natives-windows${if (osArch.contains("64")) if (osArch.startsWith("aarch64")) "-arm64" else "" else "natives-windows-x86"}"
    else -> throw Error("Unrecognized or unsupported platform. Please set \"lwjglNatives\" manually")
};


dependencies {
    implementation(project(":glow-core"))
    implementation(project(":glow-scenes"))        // the scenes — shared verbatim with the Android glow-app
    implementation(project(":glam-opengl-lwjgl"))

    implementation(platform(libs.lwjgl.bom))

    implementation(libs.lwjgl)
    implementation(libs.lwjgl.jawt)
    implementation(libs.lwjgl.opengl)
    implementation(libs.lwjgl.glfw)

    implementation(variantOf(libs.lwjgl.glfw) { classifier(lwjglNatives)})
    implementation (variantOf(libs.lwjgl.opengl) { classifier(lwjglNatives)})
    implementation (variantOf(libs.lwjgl) { classifier(lwjglNatives)})

    implementation (libs.lwjglx.lwjgl3.awt) { exclude(group = "org.lwjgl") }

    implementation("org.eclipse.platform:org.eclipse.swt.cocoa.macosx.aarch64:3.131.0") { isTransitive = false }

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}



tasks.test {
    useJUnitPlatform()
}


// --- demo run tasks ---------------------------------------------------------------------------
//
// Run any demo with e.g.:  ./gradlew :glow-demo:runHelloTriangle
// Pass -Pframes=60 to auto-close after 60 frames (forwarded as -Dglow.demo.frames to the demo JVM).

val isMacOs = arrayOf("Mac OS X", "Darwin").any(osName::startsWith)

fun registerDemo(taskName: String, demoClass: String, startOnFirstThread: Boolean) =
    tasks.register<JavaExec>(taskName) {
        group = "demos"
        description = "Runs $demoClass"
        classpath = sourceSets["main"].runtimeClasspath
        mainClass.set(demoClass)

        // GLFW and SWT need the main thread on macOS; AWT/Swing must NOT get it
        if (isMacOs && startOnFirstThread)
            jvmArgs("-XstartOnFirstThread")

        if (project.hasProperty("frames"))
            systemProperty("glow.demo.frames", project.property("frames")!!)
    }

registerDemo("runHelloTriangle",     "io.github.dualuse.glow.demo.HelloTriangleDemo",     true)
registerDemo("runImmediate",         "io.github.dualuse.glow.demo.ImmediateDemo",         true)
registerDemo("runDynamicColors",     "io.github.dualuse.glow.demo.DynamicColorsDemo",     true)
registerDemo("runVertexArray",       "io.github.dualuse.glow.demo.VertexArrayDemo",       true)
registerDemo("runIndexedMesh",       "io.github.dualuse.glow.demo.IndexedMeshDemo",       true)
registerDemo("runTexture",           "io.github.dualuse.glow.demo.TextureDemo",           true)
registerDemo("runStreamingTexture",  "io.github.dualuse.glow.demo.StreamingTextureDemo",  true)
registerDemo("runFramebuffer",       "io.github.dualuse.glow.demo.FramebufferDemo",       true)
registerDemo("runSwing",             "io.github.dualuse.glow.demo.SwingDemo",             false)
registerDemo("runSwt",               "io.github.dualuse.glow.demo.SwtDemo",               true)