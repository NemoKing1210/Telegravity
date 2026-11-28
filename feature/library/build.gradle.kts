plugins {
    id("telegravity.android.library.compose")
}

android {
    namespace = "io.github.telegravity.feature.library"
}

dependencies {
    implementation(project(":core:designsystem"))
}
