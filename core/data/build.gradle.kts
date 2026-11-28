plugins {
    id("telegravity.android.library")
    id("telegravity.hilt")
}

android {
    namespace = "io.github.telegravity.core.data"
}

dependencies {
    api(project(":core:domain"))
    implementation(project(":core:model"))
    implementation(project(":core:telegram"))
    implementation(project(":core:database"))
    implementation(project(":core:preferences"))
    implementation(project(":core:security"))

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
