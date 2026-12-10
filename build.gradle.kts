plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.sqldelight) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
}

allprojects {
    val nativeCache = rootProject.file(".tools/konan").absolutePath
    extensions.extraProperties["konan.data.dir"] = nativeCache
    extensions.extraProperties["kotlin.data.dir"] = nativeCache
}
