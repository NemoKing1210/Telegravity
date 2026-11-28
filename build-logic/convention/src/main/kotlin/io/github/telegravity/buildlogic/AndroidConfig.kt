package io.github.telegravity.buildlogic

import org.gradle.api.JavaVersion
import org.gradle.api.Project

/**
 * Shared Android configuration for every Telegravity module.
 *
 * Bytecode targets Java 17. Gradle itself may run on any JDK 17+; the build does not
 * require a locally installed JDK 17 toolchain.
 */
object AndroidConfig {
    const val APPLICATION_ID = "io.github.telegravity.app"
    const val MIN_SDK = 26
    const val COMPILE_SDK = 36
    const val TARGET_SDK = 36
    const val VERSION_CODE = 1
    const val VERSION_NAME = "0.1.0"
    val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_17
}

/**
 * Derives an Android namespace from the Gradle project path, for example
 * `:core:designsystem` becomes `io.github.telegravity.core.designsystem`.
 *
 * Modules may override the namespace in their own `android { }` block.
 */
fun Project.defaultNamespace(): String {
    val segments = path.removePrefix(":")
        .split(':')
        .map { it.replace("-", "") }
        .map { segment -> if (segment in JAVA_KEYWORDS) "${segment}module" else segment }
    return (listOf("io", "github", "telegravity") + segments).joinToString(".")
}

private val JAVA_KEYWORDS = setOf(
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
    "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
    "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
    "interface", "long", "native", "new", "package", "private", "protected", "public",
    "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
    "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false",
    "null",
)
