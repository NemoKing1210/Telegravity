import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType

plugins {
    `kotlin-dsl`
}

group = "io.github.telegravity.buildlogic"

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    implementation(libs.findLibrary("agp").get())
    implementation(libs.findLibrary("kotlin-plugin").get())
    implementation(libs.findLibrary("kotlin-compose-plugin").get())
    implementation(libs.findLibrary("ksp-plugin").get())
    implementation(libs.findLibrary("hilt-plugin").get())
    implementation(libs.findLibrary("detekt-plugin").get())
    implementation(libs.findLibrary("ktlint-plugin").get())
}
