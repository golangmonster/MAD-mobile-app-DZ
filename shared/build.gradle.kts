@file:OptIn(org.jetbrains.compose.ExperimentalComposeLibrary::class)

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
}
val withAndroid = providers.gradleProperty("skipAndroid").orNull != "true"
if (withAndroid) apply(plugin = "com.android.library")
kotlin {
    jvmToolchain(21)
    jvm()
    listOf(iosArm64(), iosSimulatorArm64(), iosX64()).forEach { target ->
        target.binaries.framework { baseName = "Shared"; isStatic = true }
    }
    if (withAndroid) androidTarget()
    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.runtime)
            implementation(libs.navigation)
            implementation(libs.compose.backhandler)
            implementation(libs.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(compose.uiTest)
        }
        jvmMain.dependencies { implementation(compose.desktop.currentOs) }
    }
}
if (withAndroid) {
    extensions.configure<com.android.build.gradle.LibraryExtension> {
        namespace = "ru.workout.journal.shared"
        compileSdk = 36
        buildToolsVersion = "36.0.0"
        defaultConfig { minSdk = 26 }
        compileOptions { sourceCompatibility = JavaVersion.VERSION_21; targetCompatibility = JavaVersion.VERSION_21 }
    }
}
