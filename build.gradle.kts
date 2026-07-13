// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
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

    // Contract parity is part of `check`/`build`, not a CI-only extra.
    plugins.withId("java") {
        tasks.named("check") { dependsOn(":checkGlamParity") }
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