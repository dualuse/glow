plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.dualuse.glam"
    compileSdk = 36

    defaultConfig {
        // GLES 3.0 (glTexStorage2D, VAOs) is available from API 18; keep reach wide.
        minSdk = 24

        consumerProguardFiles("consumer-rules.pro")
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
    // The common base of every glam-* provider: canonical GLConstants/GLErrors.
    // A plain java-library project — AGP consumes its Java 11 bytecode directly.
    api(project(":glam-constants"))
}