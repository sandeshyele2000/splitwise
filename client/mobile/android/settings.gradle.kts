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

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "spliteasy"

include(":app")

// Published PopKit is the default. Opt into a sibling checkout with -PuseLocalPopKit=true,
// or select another checkout explicitly with -PpopkitSourceDir=/path/to/popkit.
val popkitSourcePath = providers.gradleProperty("popkitSourceDir").orNull
val useLocalPopKit =
    providers.gradleProperty("useLocalPopKit").orNull?.toBoolean() ?: (popkitSourcePath != null)

if (useLocalPopKit) {
    val popkitSourceDir = file(popkitSourcePath ?: "../../../../popkit")
    require(popkitSourceDir.resolve("settings.gradle.kts").isFile) {
        "Local PopKit checkout not found. Set -PpopkitSourceDir=/path/to/popkit."
    }
    includeBuild(popkitSourceDir) {
        dependencySubstitution {
            substitute(module("io.github.sandeshyele2000:popkit")).using(project(":popkit"))
        }
    }
}
