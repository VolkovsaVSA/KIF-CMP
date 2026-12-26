import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSetTree

plugins {
    alias(kif.plugins.kotlin.multiplatform)
    alias(kif.plugins.android.library)
    alias(kif.plugins.compose.mp)
    alias(kif.plugins.compose.compiler)
}

val composeMp = kif.versions.composeMp.get()

kotlin {
    explicitApi()
    jvmToolchain(17)

    androidTarget {
        publishLibraryVariants("release")
        // Self-tests in commonTest also run as instrumented tests on a device or emulator.
        instrumentedTestVariant.sourceSetTree.set(KotlinSourceSetTree.test)
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":kifcmp-core"))
            api("org.jetbrains.compose.runtime:runtime:$composeMp")
            api("org.jetbrains.compose.ui:ui:$composeMp")
            api("org.jetbrains.compose.ui:ui-test:$composeMp")
        }
        iosMain.dependencies {
            // Owners that ComposeUIViewController gives a screen in the app; see KifHostOwners.
            implementation(kif.lifecycle.runtime.compose)
            implementation(kif.lifecycle.viewmodel.compose)
        }
        androidMain.dependencies {
            api(kif.androidx.test.ext.junit)
            // Registers the empty ComponentActivity that runComposeUiTest launches.
            api(kif.androidx.compose.ui.test.manifest)
            // Compose ui-test brings Espresso 3.5.0, which calls InputManager.getInstance().
            // Recent Android versions (seen on API 37) no longer have it, so every test fails there.
            api(kif.androidx.espresso.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("org.jetbrains.compose.foundation:foundation:$composeMp")
        }
        val androidUnitTest by getting {
            dependencies {
                implementation(kif.robolectric)
                implementation(kif.junit)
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
    namespace = "io.github.kifcmp.compose"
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
