plugins {
    id("telegravity.android.library")
    id("telegravity.hilt")
}

android {
    namespace = "io.github.telegravity.core.preferences"
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:security"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
