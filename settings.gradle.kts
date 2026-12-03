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

rootProject.name = "KrillionApps"

include(":core:common")
include(":core:designsystem")
include(":apps:manager")
include(":apps:calculator")
include(":apps:notes")
include(":apps:tasks")
include(":apps:clock")
include(":apps:sysinfo")
include(":apps:calendar")
