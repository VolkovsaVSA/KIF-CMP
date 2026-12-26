import com.vanniktech.maven.publish.MavenPublishBaseExtension

plugins {
    alias(kif.plugins.kotlin.multiplatform) apply false
    alias(kif.plugins.kotlin.android) apply false
    alias(kif.plugins.compose.mp) apply false
    alias(kif.plugins.compose.compiler) apply false
    alias(kif.plugins.android.library) apply false
    alias(kif.plugins.maven.publish) apply false
}

// Consumers substitute these coordinates with the projects of this build
// (includeBuild) or resolve them from a Maven repository.
val kifcmpVersion = kif.versions.kifcmp.get()

allprojects {
    group = "io.github.volkovsavsa.kifcmp"
    version = kifcmpVersion
}

val moduleDescriptions = mapOf(
    "kifcmp-contract" to "Identifiers of UI elements shared by screens and KIF-CMP tests.",
    "kifcmp-core" to "Driver contract, waiting rules, dependency overrides and fakes for in-process UI tests.",
    "kifcmp-compose" to "In-process UI tests for Compose Multiplatform and Jetpack Compose screens.",
    "kifcmp-espresso" to "In-process UI tests for Android View screens, built on Espresso.",
    "kifcmp-koin" to "Koin overrides for KIF-CMP tests.",
    "kifcmp-ktor" to "Stubbed Ktor client engine for KIF-CMP tests.",
)

subprojects {
    apply(plugin = "com.vanniktech.maven.publish")

    configure<MavenPublishBaseExtension> {
        // User-managed: the upload waits on https://central.sonatype.com until it is published by hand.
        publishToMavenCentral(automaticRelease = false)
        // Maven Central requires signatures; local publishing works without a key.
        if (providers.gradleProperty("signing.keyId").isPresent || providers.gradleProperty("signingInMemoryKey").isPresent) {
            signAllPublications()
        }
        pom {
            name.set(project.name)
            description.set(moduleDescriptions.getValue(project.name))
            inceptionYear.set("2026")
            url.set("https://github.com/VolkovsaVSA/KIF-CMP")
            licenses {
                license {
                    name.set("The Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    distribution.set("repo")
                }
            }
            developers {
                developer {
                    id.set("VolkovsaVSA")
                    name.set("Sergei Volkov")
                    url.set("https://github.com/VolkovsaVSA")
                }
            }
            scm {
                url.set("https://github.com/VolkovsaVSA/KIF-CMP")
                connection.set("scm:git:https://github.com/VolkovsaVSA/KIF-CMP.git")
                developerConnection.set("scm:git:ssh://git@github.com/VolkovsaVSA/KIF-CMP.git")
            }
        }
    }
}
