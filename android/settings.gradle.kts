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
}

rootProject.name = "MahallaBeast"

include(":app")
include(":core:common")
include(":core:designsystem")
include(":core:navigation")
include(":core:ui")
include(":core:report")
include(":core:uitest")
include(":core:network")
include(":core:database")
include(":core:datastore")
include(":core:analytics")
include(":core:notifications")
include(":domain")
include(":data")
include(":feature:auth")
include(":feature:onboarding")
include(":feature:home")
include(":feature:beast")
include(":feature:tasks")
include(":feature:ranking")
include(":feature:profile")
include(":feature:events")
include(":feature:inventory")
include(":feature:guest")
