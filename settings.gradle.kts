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
include(":core:model")
include(":core:domain")
include(":core:telegram")
include(":core:database")
include(":core:preferences")
include(":core:security")
include(":core:data")
include(":core:media")
include(":core:navigation")
include(":native:tdlib")
include(":feature:onboarding")
include(":feature:home")
include(":feature:chats")
include(":feature:library")
include(":feature:search")
include(":feature:settings")
include(":feature:conversation")
include(":feature:player")
