rootProject.name = "konsist-rules"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

val releaseVersion = providers.fileContents(layout.rootDirectory.file("version.properties")).asText.get()
    .lines().single { it.startsWith("version=") }.substringAfter('=').trim()
gradle.beforeProject { version = releaseVersion }
