plugins {
    id("telegravity.android.library.compose")
}

android {
    namespace = "io.github.telegravity.feature.home"
}

dependencies {
    implementation(project(":core:designsystem"))
}
