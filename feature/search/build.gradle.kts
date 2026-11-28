plugins {
    id("telegravity.android.library.compose")
}

android {
    namespace = "io.github.telegravity.feature.search"
}

dependencies {
    implementation(project(":core:designsystem"))
}
