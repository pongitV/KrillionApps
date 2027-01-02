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
include(":core:video")
include(":apps:manager")
include(":apps:calculator")
include(":apps:notes")
include(":apps:tasks")
include(":apps:clock")
include(":apps:sysinfo")
include(":apps:systemtools")
include(":apps:calendar")
include(":apps:files")
include(":apps:cleaner")
include(":apps:weather")
include(":apps:appmanager")
include(":apps:freezer")
include(":apps:gallery")
include(":apps:music")
include(":apps:video")
include(":apps:camera")
include(":apps:phone")
include(":apps:messages")
include(":apps:email")
include(":apps:launcher")
include(":apps:vpn")
include(":apps:recorder")
include(":apps:reader")
include(":apps:keyboard")
include(":apps:maps")
include(":apps:habits")
include(":apps:automations")
include(":core:storage")
include(":core:scanner")
include(":core:integration")
