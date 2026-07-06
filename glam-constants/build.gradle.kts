plugins {
    id("java-library")
}
java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

// The common base of every glam-* provider: the canonical GLConstants/GLErrors token values.
// Providers depend on this via `api`, so exactly one definition exists — no copies, no drift.