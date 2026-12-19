pluginManagement {
    val googleMirror: String? = providers.gradleProperty("orbGoogleMaven").orNull
    repositories {
        if (googleMirror != null) {
            maven { url = uri(googleMirror) }
        } else {
            google()
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    val googleMirror: String? = providers.gradleProperty("orbGoogleMaven").orNull
    repositories {
        if (googleMirror != null) {
            maven { url = uri(googleMirror) }
        } else {
            google()
        }
        mavenCentral()
    }
}

rootProject.name = "orb"
include(":app")
