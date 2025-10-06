plugins {
    id("java-library")
    id("com.github.gmazzo.buildconfig") version "4.1.2"
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

dependencies {
    compileOnly(project(":glam-dummy"))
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