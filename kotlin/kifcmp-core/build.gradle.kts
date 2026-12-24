plugins {
    alias(kif.plugins.kotlin.multiplatform)
}

kotlin {
    explicitApi()
    jvmToolchain(17)

    jvm()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        all {
            languageSettings.optIn("kotlin.time.ExperimentalTime")
        }
        commonMain.dependencies {
            api(project(":kifcmp-contract"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
