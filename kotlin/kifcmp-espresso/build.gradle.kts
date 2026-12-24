plugins {
    alias(kif.plugins.android.library)
    alias(kif.plugins.kotlin.android)
}

kotlin {
    explicitApi()
    jvmToolchain(17)
}

android {
    namespace = "io.github.kifcmp.espresso"
    compileSdk = kif.versions.androidCompileSdk.get().toInt()
    defaultConfig {
        minSdk = kif.versions.androidMinSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    publishing {
        singleVariant("release")
    }
}

dependencies {
    api(project(":kifcmp-core"))
    api(kif.androidx.espresso.core)
    api(kif.androidx.test.core)
    api(kif.androidx.test.ext.junit)
}

afterEvaluate {
    extensions.configure<PublishingExtension> {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
            }
        }
    }
}
