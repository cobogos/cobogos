pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "cobogos"

include(":brise:library")
include(":tiles:api")
include(":home")
include(":clock")
include(":phone")
include(":settings")
include(":platform:stubs")
include(":tiles:sample")
include(":tiles:demo")
