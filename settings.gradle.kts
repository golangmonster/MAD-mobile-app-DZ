pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositories { google(); mavenCentral() }
}
rootProject.name = "WorkoutJournal"
include(":core", ":shared")
if (providers.gradleProperty("skipAndroid").orNull != "true") include(":androidApp")
