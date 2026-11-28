plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.cyclonedx)
}

/**
 * Release SBOMs describe what ships, so every module only contributes its release runtime
 * classpath. Pure Kotlin modules have no Android variants and fall back to `runtimeClasspath`.
 */
subprojects {
    tasks.withType<org.cyclonedx.gradle.CyclonedxDirectTask>().configureEach {
        val androidRelease = project.configurations.findByName("releaseRuntimeClasspath") != null
        includeConfigs.set(listOf(if (androidRelease) "releaseRuntimeClasspath" else "runtimeClasspath"))
        failOnUnresolvedDependencies.set(false)
    }
}
