// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
}

// Published coordinates: io.github.dualuse:<module>. Also what a Gradle included build
// substitutes, so consumers can depend on "io.github.dualuse:glow-core" before any release.
subprojects {
    group = "io.github.dualuse"
}

/**
 * GLAM parity check.
 *
 * Every glam-* provider must expose exactly the same `public static` method signatures as the
 * glam-dummy contract (identical FQCN, swapped on the classpath at runtime). A missing or diverging
 * method would surface only as a NoSuchMethodError at runtime — this task turns it into a build
 * failure instead. GLConstants/GLErrors need no check: they exist only once, in the glam-constants
 * base project every provider depends on.
 */
val glamProviders = listOf("glam-opengl-lwjgl", "glam-opengles-lwjgl", "glam-opengles-android")

fun extractSignatures(file: File): Set<String> {
    val signature = Regex("""public\s+static\s+(?:native\s+)?([\w.\[\]<>]+)\s+(gl\w+)\s*\(([^)]*)\)""")
    return signature.findAll(file.readText()).map { m ->
        val (ret, name, params) = m.destructured
        val types = params.split(',').filter { it.isNotBlank() }.joinToString(",") { p ->
            p.trim().split(Regex("\\s+")).dropLast(1).joinToString(" ") // drop parameter name, keep type
        }
        "$ret $name($types)"
    }.toSet()
}

tasks.register("checkGlamParity") {
    group = "verification"
    description = "Verifies every glam-* provider implements the exact glam-dummy GLMethods contract."

    val dummy = file("glam-dummy/src/main/java/io/github/dualuse/glow/GLMethods.java")
    val providers = glamProviders.associateWith { file("$it/src/main/java/io/github/dualuse/glow/GLMethods.java") }

    inputs.file(dummy)
    providers.values.forEach { inputs.file(it) }

    doLast {
        val contract = extractSignatures(dummy)
        require(contract.isNotEmpty()) { "no signatures found in glam-dummy contract — extraction broken?" }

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