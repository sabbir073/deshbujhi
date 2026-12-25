pluginManagement {
    includeBuild("build-logic")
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
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "deshbujhi"

include(":app")
include(":core:model")
include(":core:network")
include(":core:datastore")
include(":core:data")
include(":core:designsystem")
include(":core:notifications")
include(":feature:home")
include(":feature:map")
include(":feature:round")
include(":feature:classroom")
include(":feature:settings")
include(":feature:social")
include(":feature:start")
