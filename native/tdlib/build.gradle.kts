plugins {
    id("telegravity.android.library")
}

android {
    namespace = "io.github.telegravity.nativetdlib"

    sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/tdlib/jniLibs"))
}

val tdlibJniLibsDir = layout.buildDirectory.dir("generated/tdlib/jniLibs")

/**
 * Native artifacts are produced out-of-tree by scripts/build-tdlib-android.sh and are not
 * committed. A missing directory is a supported state: the app then reports the native
 * library as unavailable instead of failing to build.
 */
val copyTdLibJniLibs = tasks.register<Copy>("copyTdLibJniLibs") {
    val sourceDir = layout.projectDirectory.dir("libs")
    onlyIf { sourceDir.asFile.exists() }
    from(sourceDir)
    include("**/*.so")
    into(tdlibJniLibsDir)
}

tasks.named("preBuild").configure {
    dependsOn(copyTdLibJniLibs)
}

dependencies {
    testImplementation(libs.junit)
}
