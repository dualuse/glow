plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "io.github.dualuse.glow.glam"   // the code package is io.github.dualuse.glow (the identical-FQCN contract)
    compileSdk = 36

    defaultConfig {
        // GLES 3.0 entry points (glTexStorage2D, VAOs) exist from API 18, but 24 is the
        // lowest level the toolchain and Java 11 bytecode are exercised against.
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

    publishing {
        singleVariant("release") {     // the publishable AAR component, with the Central-required jars
            withSourcesJar()
            withJavadocJar()
        }
    }
}

dependencies {
    // The common base of every glam-* provider: canonical GLConstants/GLErrors.
    // A plain java-library project — AGP consumes its Java 11 bytecode directly.
    api(project(":glam-constants"))
}