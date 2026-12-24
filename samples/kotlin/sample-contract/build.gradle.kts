plugins {
    alias(kif.plugins.kotlin.multiplatform)
    id("io.github.volkovsavsa.kifcmp.contracts")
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

kifContracts {
    sources.from("src/commonMain/kotlin/io/github/kifcmp/sample/contract/LoginContract.kt")
    swift("tests") {
        file.set(rootProject.file("../ios/KifSampleAppTests/Generated/KifContracts.swift"))
    }
    swift("app") {
        file.set(rootProject.file("../ios/KifSampleApp/Generated/ScreenIds.swift"))
        rootName.set("ScreenIds")
        idType.set("String")
    }
}
