plugins {
    id("telegravity.android.library.compose")
}

android {
    namespace = "io.github.telegravity.feature.onboarding"
}

dependencies {
    implementation(project(":core:designsystem"))
}
