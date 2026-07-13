pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)

    repositories {
        google()
        mavenCentral()
    }


    versionCatalogs {
        create("libs") {
            from(files("versions.toml")) // custom path
        }
    }
}

rootProject.name = "glow"
include("glam-constants")
include("glam-opengles-android")
include("glam-opengles-lwjgl")
include("glam-opengl-lwjgl")
include("glam-api")
include("glam-record")
include("glow-core")
include("glow-app")

include("glow-demo")
include("glow-scenes")
include("glow-verify")