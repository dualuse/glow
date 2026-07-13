// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.nmcp.aggregation)   // Maven Central Portal uploads (aggregated over all publications)
}

/**
 * Version from git history: tags name releases, everything else derives from them.
 *
 * A `v0.1.0` tag builds `0.1.0`; three commits later builds `0.1.0-3-g<sha>`; an uncommitted
 * working tree appends `-dirty`; before the first version tag builds `0.0.0-g<sha>`. Requires
 * the full history (non-shallow clone) once tags exist — CI checks out with `fetch-depth: 0`.
 * `./gradlew printVersion` shows the result.
 */
val gitVersion = runCatching {
    val described = providers.exec {
        commandLine("git", "describe", "--tags", "--match", "v*", "--always", "--dirty", "--first-parent")
        isIgnoreExitValue = true
    }.standardOutput.asText.get().trim()

    when {
        described.isEmpty() -> "0.0.0-nogit"                     // git present but not a repo
        described.startsWith("v") -> described.removePrefix("v") // v0.1.0[-3-g<sha>][-dirty]
        else -> "0.0.0-g$described"                              // no version tag yet: <sha>[-dirty]
    }
}.getOrDefault("0.0.0-nogit")                                    // no git at all (e.g. source zip)

// Published coordinates: io.github.dualuse.glow:<module>@<gitVersion> — the group carries the
// project (AndroidX-style), the artifact names the module; glam-* artifacts are the deliberately
// separable backend layer. Also what a Gradle included build substitutes, so consumers can depend
// on "io.github.dualuse.glow:glow-core" before any release.
allprojects {
    version = gitVersion
}
subprojects {
    group = "io.github.dualuse.glow"

    // Reproducible, identifiable artifacts: byte-identical archives for the same sources (a
    // must once artifacts are signed), and every jar names the exact build it came from.
    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
    tasks.withType<Jar>().configureEach {
        manifest.attributes["Implementation-Title"] = project.name
        manifest.attributes["Implementation-Version"] = project.version
    }

    // Contract parity is part of `check`/`build`, not a CI-only extra — and bytecode really
    // targets Java 11 (M6): `release` checks API usage against the 11 class library, where
    // source/target alone would let a post-11 API slip through on a newer build JDK.
    plugins.withId("java") {
        tasks.named("check") { dependsOn(":checkGlamParity") }
        tasks.withType<JavaCompile>().configureEach { options.release.set(11) }
    }
}

tasks.register("printVersion") {
    group = "help"
    description = "Prints the git-derived project version."
    val current = gitVersion
    doLast { println(current) }
}

/**
 * GLAM parity check.
 *
 * Every glam-* provider must expose exactly the same `public static` method signatures as the
 * glam-api contract (identical FQCN, swapped on the classpath at runtime). A missing or diverging
 * method would surface only as a NoSuchMethodError at runtime — this task turns it into a build
 * failure instead. GLConstants/GLErrors need no check: they exist only once, in the glam-constants
 * base project every provider depends on.
 */
val glamProviders = listOf("glam-opengl-lwjgl", "glam-opengles-lwjgl", "glam-opengles-android", "glam-record")

/*
 * Javadoc at publish quality: doclint runs everywhere with the `missing` category relaxed. Every
 * public member of the glow modules carries at least a summary sentence (driven to zero gaps in
 * the S1 docs pass; @return-style one-liners are house style); what `missing` would add on top is
 * @param boilerplate on ~500 documented one-line fluent methods ("@param x the x coordinate") and
 * per-method prose on the mechanical glam contract mirrors, where the Khronos man pages are the
 * documentation. Reference errors, bad HTML, and broken links still fail loudly.
 */
subprojects {
    tasks.withType<Javadoc>().configureEach {
        (options as StandardJavadocDocletOptions).apply {
            addStringOption("Xdoclint:all,-missing", "-quiet")
            addStringOption("Xmaxwarns", "1000")
        }
    }
}

/*
 * Platform selection for the desktop shells (glow-demo, glow-verify), computed once here.
 * Unrecognized platforms get null + a warning instead of a configuration-time failure — only the
 * demo/verify run tasks actually need natives; building every other module must keep working.
 */
val osName = System.getProperty("os.name")!!
val osArch = System.getProperty("os.arch")!!
val isArm64 = arrayOf("arm64", "aarch64", "armv8").any(osArch::startsWith)

extra["isMacOs"] = arrayOf("Mac OS X", "Darwin").any(osName::startsWith)

extra["lwjglNatives"] = when {
    arrayOf("Linux", "SunOS", "Unix").any(osName::startsWith) -> "natives-linux" + if (isArm64) "-arm64" else ""
    arrayOf("Mac OS X", "Darwin").any(osName::startsWith) -> "natives-macos" + if (isArm64) "-arm64" else ""
    osName.startsWith("Windows") -> "natives-windows" + if (isArm64) "-arm64" else if (osArch.contains("64")) "" else "-x86"
    else -> null.also { logger.warn("glow: unrecognized platform $osName/$osArch - LWJGL natives not selected, demos and verifyRendering will not run here") }
}

// SWT ships one artifact per windowing system x arch (cocoa/gtk/win32), all on Maven Central
extra["swtArtifact"] = when {
    arrayOf("Mac OS X", "Darwin").any(osName::startsWith) -> "org.eclipse.swt.cocoa.macosx." + (if (isArm64) "aarch64" else "x86_64")
    osName.startsWith("Linux") -> "org.eclipse.swt.gtk.linux." + (if (isArm64) "aarch64" else "x86_64")
    osName.startsWith("Windows") -> "org.eclipse.swt.win32.win32." + (if (isArm64) "aarch64" else "x86_64")
    else -> null
}

tasks.register("checkGlamParity") {
    group = "verification"
    description = "Verifies every glam-* provider implements the exact glam-api GLMethods contract."

    val contractSource = file("glam-api/src/main/java/io/github/dualuse/glow/GLMethods.java")
    val providers = glamProviders.associateWith { file("$it/src/main/java/io/github/dualuse/glow/GLMethods.java") }

    inputs.file(contractSource)
    providers.values.forEach { inputs.file(it) }

    doLast {
        // local to the action on purpose: capturing a script-level function here would drag the
        // whole script object into the task's serialized state (configuration-cache hostile)
        val signature = Regex("""public\s+static\s+(?:native\s+)?([\w.\[\]<>]+)\s+(gl\w+)\s*\(([^)]*)\)""")
        val extractSignatures = { file: File ->
            signature.findAll(file.readText()).map { m ->
                val (ret, name, params) = m.destructured
                val types = params.split(',').filter { it.isNotBlank() }.joinToString(",") { p ->
                    p.trim().split(Regex("\\s+")).dropLast(1).joinToString(" ") // drop parameter name, keep type
                }
                "$ret $name($types)"
            }.toSet()
        }

        val contract = extractSignatures(contractSource)
        require(contract.isNotEmpty()) { "no signatures found in glam-api contract — extraction broken?" }

        val problems = StringBuilder()
        for ((module, source) in providers) {
            val actual = extractSignatures(source)
            val missing = contract - actual
            val extra = actual - contract
            if (missing.isNotEmpty())
                problems.append("\n$module is MISSING:\n").append(missing.sorted().joinToString("\n") { "  $it" })
            if (extra.isNotEmpty())
                problems.append("\n$module has EXTRA (not in contract):\n").append(extra.sorted().joinToString("\n") { "  $it" })
        }
        if (problems.isNotEmpty())
            throw GradleException("GLAM contract parity violated:$problems")

        println("GLAM parity OK: ${contract.size} contract methods matched in ${providers.size} providers.")
    }
}
/*
 * Publishing (release-todo §2): the eight publishable modules — seven java libraries plus the
 * Android AAR — publish to io.github.dualuse.glow:<module>@<gitVersion> with full Central-grade
 * POMs, sources and javadoc jars, and (when the key is present) GPG signatures.
 *
 * The one non-standard move, and the load-bearing one: glow-core's `compileOnlyApi(glam-api)`
 * is deliberately absent from the POM Gradle generates (compile-only deps don't map to Maven),
 * but pure-Maven consumers read only the POM — so glow-core injects glam-api there explicitly
 * with `provided` scope, making the two-line consumer recipe work identically for Gradle
 * (module metadata) and Maven (POM) consumers.
 *
 * Signing activates only when GLOW_SIGNING_KEY is set (an ASCII-armored PGP key; the passphrase
 * in GLOW_SIGNING_PASSWORD) — local publishToMavenLocal stays unsigned and friction-free.
 */
val publishedDescriptions = mapOf(
    "glam-constants" to "The canonical GL constants of the GLAM contract - one definition, shared by every provider.",
    "glam-api" to "The GLAM contract: the full static GL surface Glow compiles against; throws until a real provider is on the runtime classpath.",
    "glam-record" to "The recording GLAM provider - a test double that logs every GL call for call-sequence assertions, no context needed.",
    "glam-opengl-lwjgl" to "Desktop OpenGL GLAM provider, backed by LWJGL 3.",
    "glam-opengles-lwjgl" to "OpenGL ES GLAM provider, backed by LWJGL 3.",
    "glam-opengles-android" to "Android OpenGL ES GLAM provider, delegating 1:1 to android.opengl.GLES20/30.",
    "glow-core" to "GL Object Wrappers: deferred, no-magic OpenGL object wrappers for Java - describe now, render later.",
    "glow-scenes" to "Renderable example scenes for Glow - what to draw, zero platform code, shared verbatim between desktop and Android."
)

fun org.gradle.api.publish.maven.MavenPom.glowPom(moduleName: String) {
    name.set(moduleName)
    description.set(publishedDescriptions.getValue(moduleName))
    url.set("https://github.com/dualuse/glow")
    licenses {
        license {
            name.set("MIT License")
            url.set("https://github.com/dualuse/glow/blob/main/LICENSE")
        }
    }
    developers {
        developer {
            id.set("Holzschneider")
            name.set("Philipp Holzschneider")
            url.set("https://github.com/Holzschneider")
        }
    }
    scm {
        url.set("https://github.com/dualuse/glow")
        connection.set("scm:git:https://github.com/dualuse/glow.git")
        developerConnection.set("scm:git:git@github.com:dualuse/glow.git")
    }
}

subprojects {
    if (name !in publishedDescriptions.keys) return@subprojects

    apply(plugin = "maven-publish")
    apply(plugin = "signing")

    // the seven plain-java libraries; the Android AAR is wired below via the AGP hook
    plugins.withId("java") {
        extensions.configure<JavaPluginExtension> {
            withSourcesJar()
            withJavadocJar()
        }

        extensions.configure<org.gradle.api.publish.PublishingExtension> {
            publications.create("maven", org.gradle.api.publish.maven.MavenPublication::class.java) {
                from(components["java"])
                pom { glowPom(project.name) }

                if (project.name == "glow-core") pom.withXml {
                    // Gradle publishes compileOnlyApi(glam-api) with `compile` scope — which for
                    // Maven readers means RUNTIME too, putting the throwing contract on consumer
                    // runtime classpaths (provider-shadowing hazard, see the README's
                    // troubleshooting table). Rewrite it to `provided`: compile-visible, never
                    // on the runtime classpath — the Maven twin of compileOnlyApi.
                    val rewritten = (asNode().get("dependencies") as groovy.util.NodeList)
                        .filterIsInstance<groovy.util.Node>()
                        .flatMap { (it.get("dependency") as groovy.util.NodeList).filterIsInstance<groovy.util.Node>() }
                        .filter { ((it.get("artifactId") as groovy.util.NodeList).text()) == "glam-api" }
                        .onEach { dep ->
                            (dep.get("scope") as groovy.util.NodeList).filterIsInstance<groovy.util.Node>()
                                .forEach { it.setValue("provided") }
                        }.count()
                    require(rewritten == 1) { "expected exactly one glam-api dependency in glow-core's POM, found $rewritten" }
                }
            }
        }
    }

    // the Android AAR: publication from the release component (available after AGP evaluates;
    // singleVariant("release") with sources/javadoc lives in the module's own android block)
    plugins.withId("com.android.library") {
        afterEvaluate {
            extensions.configure<org.gradle.api.publish.PublishingExtension> {
                publications.create("maven", org.gradle.api.publish.maven.MavenPublication::class.java) {
                    from(components["release"])
                    pom { glowPom(project.name) }
                }
            }
        }
    }

    extensions.configure<org.gradle.plugins.signing.SigningExtension> {
        val key = providers.environmentVariable("GLOW_SIGNING_KEY").orNull
        val password = providers.environmentVariable("GLOW_SIGNING_PASSWORD").orNull
        if (key != null) {
            useInMemoryPgpKeys(key, password)
            sign(extensions.getByType(org.gradle.api.publish.PublishingExtension::class.java).publications)
        }
    }
}

// One `./gradlew nmcpPublishAggregation` uploads everything to the Central Portal.
// Credentials: a Portal token from central.sonatype.com (Account > Generate User Token).
nmcpAggregation {
    centralPortal {
        username = providers.environmentVariable("CENTRAL_PORTAL_USERNAME")
        password = providers.environmentVariable("CENTRAL_PORTAL_PASSWORD")
        publishingType = "USER_MANAGED"   // uploads a deployment for review; release by hand in the portal UI
    }
    publishAllProjectsProbablyBreakingProjectIsolation()
}
