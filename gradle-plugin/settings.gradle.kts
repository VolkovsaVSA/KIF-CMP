pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
    versionCatalogs {
        create("kif") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "kifcmp-gradle-plugin"
