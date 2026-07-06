plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.dualuse.glow.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.dualuse.glow.app"
        minSdk = 26   // adaptive launcher icons need 26; the glam library itself runs from 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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

dependencies {
    // The whole point of this app: the SAME scene classes the desktop demos draw,
    // running over the Android GLES provider instead of the LWJGL one.
    implementation(project(":glow-core"))
    implementation(project(":glow-scenes"))
    implementation(project(":glam-opengles-android"))

    implementation(libs.appcompat)
    implementation(libs.material)
}