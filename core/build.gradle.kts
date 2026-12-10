plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}
val withAndroid = providers.gradleProperty("skipAndroid").orNull != "true"
if (withAndroid) apply(plugin = "com.android.library")

kotlin {
    jvmToolchain(21)
    jvm()
    iosArm64()
    iosSimulatorArm64()
    iosX64()
    if (withAndroid) androidTarget()
    sourceSets {
        commonMain.dependencies {
            implementation(libs.coroutines.core)
            api(libs.datetime)
            implementation(libs.serialization.json)
            api(libs.sqldelight.runtime)
        }
        commonTest.dependencies { implementation(kotlin("test")); implementation(libs.coroutines.test) }
        jvmMain.dependencies { implementation(libs.sqldelight.jvm) }
        iosMain.dependencies { implementation(libs.sqldelight.native) }
        if (withAndroid) getByName("androidMain").dependencies { implementation(libs.sqldelight.android) }
    }
}
if (withAndroid) {
    extensions.configure<com.android.build.gradle.LibraryExtension> {
        namespace = "ru.workout.journal.core"
        compileSdk = 36
        buildToolsVersion = "36.0.0"
        defaultConfig { minSdk = 26 }
        compileOptions { sourceCompatibility = JavaVersion.VERSION_21; targetCompatibility = JavaVersion.VERSION_21 }
    }
}
sqldelight { databases { create("JournalDatabase") { packageName.set("ru.workout.journal.db") } } }
