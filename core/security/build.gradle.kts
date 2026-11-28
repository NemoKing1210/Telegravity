plugins {
    id("telegravity.android.library")
    id("telegravity.hilt")
}

android {
    namespace = "io.github.telegravity.core.security"
}

dependencies {
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
