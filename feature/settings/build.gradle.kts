plugins {
    id("telegravity.android.library.compose")
}

android {
    namespace = "io.github.telegravity.feature.settings"
}

dependencies {
    implementation(project(":core:designsystem"))
}
