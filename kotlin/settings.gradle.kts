pluginManagement {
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
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "kif-cmp"

include(":kifcmp-contract")
include(":kifcmp-core")
include(":kifcmp-compose")
include(":kifcmp-espresso")
include(":kifcmp-koin")
include(":kifcmp-ktor")
