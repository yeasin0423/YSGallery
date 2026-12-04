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
        // NextLib's software video decoders (FFmpeg) are published here, not on Maven Central.
        maven("https://jitpack.io") {
            content { includeGroup("com.github.anilbeesetti.nextlib") }
        }
    }
}

rootProject.name = "Gallery"
include(":app")
