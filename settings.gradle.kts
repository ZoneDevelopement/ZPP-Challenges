rootProject.name = "ZPP-Challenges"

pluginManagement {
    repositories { gradlePluginPortal(); mavenCentral() }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
        maven("https://jitpack.io") {
            content { includeGroupByRegex("com\\.github\\..*") }
        }
    }
}

val localApi = settingsDir.canonicalFile.parentFile.resolve("ZPP-Api")

// Build against the local api/ checkout when it exists. Disable with -PlocalApi=false.
if (localApi.resolve("settings.gradle.kts").exists() && providers.gradleProperty("localApi").orNull != "false") {
    includeBuild(localApi) {
        dependencySubstitution {
            substitute(module("com.github.ZoneDevelopement:ZonePracticePro-Api")).using(project(":"))
        }
    }
}
