plugins {
    id("java-library")
}
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    // The common base of every glam-* provider: canonical GLConstants/GLErrors.
    // `api` so consumers compiling against the contract see the constants transitively.
    api(project(":glam-constants"))
}