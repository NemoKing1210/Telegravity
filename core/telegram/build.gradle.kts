plugins {
    id("telegravity.android.library")
    id("telegravity.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.telegravity.core.telegram"
}

dependencies {
    implementation(project(":native:tdlib"))
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":core:security"))

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
