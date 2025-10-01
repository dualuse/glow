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

//    implementation("org.eclipse.platform:org.eclipse.swt.cocoa.macosx.aarch64:3.131.0")


    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}



tasks.test {
    useJUnitPlatform()
}