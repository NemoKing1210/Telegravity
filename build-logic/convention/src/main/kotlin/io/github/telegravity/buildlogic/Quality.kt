package io.github.telegravity.buildlogic

import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/**
 * Applies formatting and static analysis to a module. Both plugins are applied by id so a
 * module's own build script stays declarative.
 */
fun Project.configureQuality() {
    pluginManager.apply("io.gitlab.arturbosch.detekt")
    pluginManager.apply("org.jlleitschuh.gradle.ktlint")

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        parallel = true
        config.setFrom(rootProject.files("config/detekt/detekt.yml"))
    }

    extensions.configure<KtlintExtension> {
        filter {
            exclude { it.file.path.contains("/build/") }
        }
    }
}
