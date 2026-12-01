import java.util.Properties

plugins {
    id("telegravity.android.application")
    id("telegravity.hilt")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val telegramApiId = (
    localProperties.getProperty("telegram.apiId")
        ?: System.getenv("TELEGRAM_API_ID")
        ?: "0"
    ).toIntOrNull() ?: 0
val telegramApiHash = localProperties.getProperty("telegram.apiHash")
    ?: System.getenv("TELEGRAM_API_HASH")
    ?: ""

// Demo mode replaces the Telegram session with scripted content. It is debug-only, and it is
// on by default exactly when this build has no API credentials to talk to Telegram with.
val demoMode = when (val property = providers.gradleProperty("telegravity.demo").orNull) {
    null -> telegramApiId == 0 || telegramApiHash.isBlank()
    else -> property.toBooleanStrictOrNull()
        ?: throw GradleException("telegravity.demo must be true or false, was '$property'")
}

// Release signing material is never committed. Provide keystore.properties (git-ignored)
// or the matching environment variables; otherwise release builds stay unsigned and are
// not installable, so release work always requires the maintainer's keystore.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun signingValue(property: String, env: String): String? =
    keystoreProperties.getProperty(property) ?: System.getenv(env)

val releaseStorePath = signingValue("storeFile", "TELEGRAVITY_KEYSTORE_PATH")
val releaseStorePassword = signingValue("storePassword", "TELEGRAVITY_KEYSTORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "TELEGRAVITY_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "TELEGRAVITY_KEY_PASSWORD")
val releaseStore = releaseStorePath?.let { rootProject.file(it) }
val hasReleaseSigning = releaseStore != null &&
    releaseStore.isFile &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()
if (releaseStorePath != null && !hasReleaseSigning) {
    logger.warn(
        "Release signing is configured but incomplete: provide storeFile, storePassword, " +
            "keyAlias and keyPassword through keystore.properties or TELEGRAVITY_* variables."
    )
}

android {
    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        buildConfigField("int", "TELEGRAM_API_ID", telegramApiId.toString())
        buildConfigField("String", "TELEGRAM_API_HASH", "\"${telegramApiHash.escapeForBuildConfig()}\"")
        testInstrumentationRunner = "io.github.telegravity.app.HiltTestRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStore
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            buildConfigField("boolean", "DEMO_MODE", demoMode.toString())
        }
        getByName("release") {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:data"))
    implementation(project(":core:media"))
    implementation(project(":core:navigation"))
    implementation(project(":core:telegram"))
    implementation(project(":native:tdlib"))
    implementation(project(":feature:home"))
    implementation(project(":feature:chats"))
    implementation(project(":feature:library"))
    implementation(project(":feature:search"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:conversation"))
    implementation(project(":feature:player"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
}

private fun String.escapeForBuildConfig(): String = replace("\\", "\\\\").replace("\"", "\\\"")
