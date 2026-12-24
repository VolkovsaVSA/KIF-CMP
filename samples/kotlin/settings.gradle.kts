pluginManagement {
    // Swift constants generator (io.github.volkovsavsa.kifcmp.contracts).
    includeBuild("../../gradle-plugin")
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("kif") {
            from(files("../../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "kif-cmp-samples"

// Resolves io.github.volkovsavsa.kifcmp:* from the framework sources, the same way any
// consumer project connects the framework before it is published.
includeBuild("../../kotlin")

include(":sample-contract")
include(":sample-robots")
include(":sample-shared")
include(":sample-android-views")
