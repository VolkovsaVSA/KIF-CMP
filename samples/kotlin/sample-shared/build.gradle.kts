import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSetTree

plugins {
    alias(kif.plugins.kotlin.multiplatform)
    alias(kif.plugins.android.library)
    alias(kif.plugins.compose.mp)
    alias(kif.plugins.compose.compiler)
}

kotlin {
    jvmToolchain(17)

    androidTarget {
        // commonTest also runs as instrumented tests: ./gradlew connectedDebugAndroidTest
        instrumentedTestVariant.sourceSetTree.set(KotlinSourceSetTree.test)
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        all {
            languageSettings.optIn("kotlin.time.ExperimentalTime")
        }
        commonMain.dependencies {
            api(project(":sample-contract"))
            implementation(kif.compose.runtime)
            implementation(kif.compose.foundation)
            implementation(kif.compose.material3)
            implementation(kif.ktor.client.core)
            implementation(kif.koin.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(project(":sample-robots"))
            implementation("io.github.volkovsavsa.kifcmp:kifcmp-compose")
            implementation("io.github.volkovsavsa.kifcmp:kifcmp-koin")
            implementation("io.github.volkovsavsa.kifcmp:kifcmp-ktor")
        }
        val androidUnitTest by getting {
            dependencies {
                // Local (JVM) mode of the same commonTest classes. Not a device check.
                implementation(kif.robolectric)
            }
        }
        val androidInstrumentedTest by getting {
            dependencies {
                implementation(kif.androidx.test.runner)
            }
        }
    }
}

android {
    namespace = "io.github.kifcmp.sample.shared"
    compileSdk = kif.versions.androidCompileSdk.get().toInt()
    defaultConfig {
        minSdk = kif.versions.androidMinSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}
