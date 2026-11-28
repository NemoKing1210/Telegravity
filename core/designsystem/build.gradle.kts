plugins {
    id("telegravity.android.library.compose")
}

android {
    namespace = "io.github.telegravity.core.designsystem"
}

dependencies {
    implementation(libs.androidx.compose.material3)
}
