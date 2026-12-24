plugins {
    alias(kif.plugins.kotlin.multiplatform)
}

// Test-only module: robots shared by the Compose tests and the Android View tests.
kotlin {
    jvmToolchain(17)

    jvm()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":sample-contract"))
            api("io.github.volkovsavsa.kifcmp:kifcmp-core")
        }
    }
}
