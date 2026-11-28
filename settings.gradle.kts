pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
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

rootProject.name = "Telegravity"

include(":app")
include(":core:designsystem")
include(":native:tdlib")
include(":feature:onboarding")
include(":feature:home")
include(":feature:chats")
include(":feature:library")
include(":feature:search")
include(":feature:settings")
