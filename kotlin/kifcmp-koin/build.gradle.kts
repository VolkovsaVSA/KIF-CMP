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
        commonMain.dependencies {
            api(project(":kifcmp-core"))
            api(kif.koin.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
