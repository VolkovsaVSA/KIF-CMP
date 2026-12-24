plugins {
    alias(kif.plugins.android.application)
    alias(kif.plugins.kotlin.android)
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }
}

android {
    namespace = "io.github.kifcmp.sample.views"
    compileSdk = kif.versions.androidCompileSdk.get().toInt()
    defaultConfig {
        applicationId = "io.github.kifcmp.sample.views"
        minSdk = kif.versions.androidMinSdk.get().toInt()
        targetSdk = kif.versions.androidCompileSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    // One test class for both modes: instrumented (device) and local (Robolectric).
    sourceSets {
        getByName("test").java.srcDir("src/sharedTest/kotlin")
        getByName("androidTest").java.srcDir("src/sharedTest/kotlin")
    }
}

dependencies {
    implementation(project(":sample-shared"))
    implementation(kif.kotlinx.coroutines.android)

    testImplementation(project(":sample-robots"))
    testImplementation("io.github.volkovsavsa.kifcmp:kifcmp-espresso")
    testImplementation("io.github.volkovsavsa.kifcmp:kifcmp-ktor")
    testImplementation(kif.robolectric)
    testImplementation(kif.junit)

    androidTestImplementation(project(":sample-robots"))
    androidTestImplementation("io.github.volkovsavsa.kifcmp:kifcmp-espresso")
    androidTestImplementation("io.github.volkovsavsa.kifcmp:kifcmp-ktor")
    androidTestImplementation(kif.androidx.test.runner)
}
