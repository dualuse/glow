plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.dualuse.glow"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.dualuse.glow"
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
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
    implementation(libs.appcompat)
    implementation(libs.material)

    implementation(project(":glow-core"))
    implementation(project(":glam-opengles-android"))

    testImplementation(libs.junit)
    testImplementation(project(":glam-opengl-lwjgl"))
    testImplementation(project(":glam-opengles-lwjgl"))

    implementation(platform(libs.lwjgl.bom))
    implementation(libs.lwjgl)
    implementation(libs.lwjgl.opengl)
    implementation (variantOf(libs.lwjgl) { classifier("natives-macos-arm64")})
    implementation (variantOf(libs.lwjgl.opengl) { classifier("natives-macos-arm64")})

    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

