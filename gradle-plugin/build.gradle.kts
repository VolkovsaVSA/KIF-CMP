import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    `java-gradle-plugin`
    alias(kif.plugins.maven.publish)
    alias(kif.plugins.kotlin.jvm)
}

group = "io.github.volkovsavsa.kifcmp"
version = kif.versions.kifcmp.get()

kotlin {
    jvmToolchain(17)
    compilerOptions {
        // Runs inside the consumer's Gradle, whose embedded Kotlin may be older.
        apiVersion.set(KotlinVersion.KOTLIN_2_0)
        languageVersion.set(KotlinVersion.KOTLIN_2_0)
    }
}

gradlePlugin {
    plugins {
        create("kifContracts") {
            id = "io.github.volkovsavsa.kifcmp.contracts"
            implementationClass = "io.github.kifcmp.gradle.KifContractsPlugin"
            displayName = "KIF-CMP contracts"
            description = "Generates Swift KifId constants from Kotlin screen contracts."
        }
    }
}

dependencies {
    testImplementation(kotlin("test"))
}

mavenPublishing {
    // User-managed: the upload waits on https://central.sonatype.com until it is published by hand.
    publishToMavenCentral(automaticRelease = false)
    // Maven Central requires signatures; local publishing works without a key.
    if (providers.gradleProperty("signing.keyId").isPresent || providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }
    pom {
        name.set("kifcmp-gradle-plugin")
        description.set("Generates Swift KifId constants from Kotlin screen contracts.")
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

tasks.test {
    useJUnitPlatform()
}
