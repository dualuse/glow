plugins {
    id("java-library")
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    // All scenes are backend-agnostic on purpose: compiled against the glam contract only.
    // The contract (glam-api) rides along on the compile classpath via glow-core's
    // compileOnlyApi — no explicit dependency needed here. The consuming shell (glow-demo on
    // desktop, glow-app on Android) supplies the real glam-* provider at runtime — the same
    // scene classes draw everywhere.
    api(project(":glow-core"))
}