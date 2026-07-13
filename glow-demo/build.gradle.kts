plugins {
    id("java")
}



// Platform selection is shared with glow-verify and lives in the root build.
val lwjglNatives = rootProject.extra["lwjglNatives"] as String?
val swtArtifact = rootProject.extra["swtArtifact"] as String?
val isMacOs = rootProject.extra["isMacOs"] as Boolean


dependencies {
    implementation(project(":glow-core"))
    implementation(project(":glow-scenes"))        // the scenes — shared verbatim with the Android glow-app
    implementation(project(":glam-opengl-lwjgl"))

    implementation(platform(libs.lwjgl.bom))

    implementation(libs.lwjgl)
    implementation(libs.lwjgl.jawt)
    implementation(libs.lwjgl.opengl)
    implementation(libs.lwjgl.glfw)

    if (lwjglNatives != null) {
        runtimeOnly(variantOf(libs.lwjgl.glfw) { classifier(lwjglNatives) })
        runtimeOnly(variantOf(libs.lwjgl.opengl) { classifier(lwjglNatives) })
        runtimeOnly(variantOf(libs.lwjgl) { classifier(lwjglNatives) })
    }

    implementation (libs.lwjglx.lwjgl3.awt) { exclude(group = "org.lwjgl") }

    // SWT: the artifact matching this machine's windowing system; unknown platforms still compile
    // (Linux artifact, compile-only) - the SWT demo just cannot launch there
    if (swtArtifact != null)
        implementation("org.eclipse.platform:$swtArtifact:${libs.versions.swt.get()}") { isTransitive = false }
    else
        compileOnly("org.eclipse.platform:org.eclipse.swt.gtk.linux.x86_64:${libs.versions.swt.get()}") { isTransitive = false }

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