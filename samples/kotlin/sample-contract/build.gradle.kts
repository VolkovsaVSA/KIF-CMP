plugins {
    alias(kif.plugins.kotlin.multiplatform)
}

kotlin {
    jvmToolchain(17)

    jvm()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // Release-safe: identifiers only.
            api("io.github.volkovsavsa.kifcmp:kifcmp-contract")
        }
    }
}
