plugins {
    alias(kif.plugins.kotlin.multiplatform)
}

// The only KIF-CMP artifact that may be part of a release build: identifiers and nothing else.
kotlin {
    explicitApi()
    jvmToolchain(17)

    jvm()
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
