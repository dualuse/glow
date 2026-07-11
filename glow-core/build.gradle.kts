plugins {
    id("java-library")
    id("com.github.gmazzo.buildconfig") version "4.1.2"
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    // The GL constants are part of the backend-neutral contract — expose them to every consumer,
    // so Glow code can `import static ...GLConstants.*` without a provider on the compile classpath.
    api(project(":glam-constants"))

    // The GL *methods* stay provider-supplied: compile against the throwing contract only.
    // compileOnlyApi (not compileOnly) re-exports the contract to consumers' COMPILE classpaths —
    // so application code can call raw gl* next to Glow objects without ever declaring glam-api —
    // while keeping it off every runtime classpath, where exactly one real provider must sit.
    compileOnlyApi(project(":glam-api"))

    // Tests run against glam-api on purpose: every GL entry point throws, which lets the suite
    // PROVE the deferral contract — configuration calls must never touch GL, bind/flush must.
    // (compileOnlyApi deps are absent from the test RUNTIME classpath, so this is required for
    // the tests to run at all; with glam-constants as a real project there are no duplicate classes.)
    testImplementation(project(":glam-api"))
    testImplementation(libs.junit)
}


/*


sourceSets {
    create("debug") {
        java.srcDirs("src/main/java")
    }
    create("release") {
        java.srcDirs("src/main/java")
    }
}


//buildConfig {
//    sourceSets.forEach { sourceSet ->
//        forSourceSet(sourceSet.name) {
//        packageName("io.github.dualuse.glow")
//            buildConfigField("String", "VERSION", "\"${project.version}\"")
//            buildConfigField("boolean", "debug", "${sourceSet.name == "debug"}")
//        }
//    }
//}

tasks.register<Jar>("debugJar") {
    from(sourceSets["debug"].output)
    archiveClassifier.set("debug")
}

tasks.register<Jar>("releaseJar") {
    from(sourceSets["release"].output)
    archiveClassifier.set("release")
}

artifacts {
    add("archives", tasks["debugJar"])
    add("archives", tasks["releaseJar"])
}

 */