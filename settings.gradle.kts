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
        maven("https://jitpack.io") // ✅ Añadido para MPAndroidChart
    }
}

dependencyResolutionManagement {
    // Cambiamos a PREFER_SETTINGS para que use estos repositorios globalmente
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io") // ✅ Añadido también aquí
    }
}

rootProject.name = "monitor"
include(":app")
