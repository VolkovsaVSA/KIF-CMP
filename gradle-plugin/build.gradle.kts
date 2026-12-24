import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    `java-gradle-plugin`
    `maven-publish`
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

tasks.test {
    useJUnitPlatform()
}
