plugins {
    alias(kif.plugins.kotlin.multiplatform) apply false
    alias(kif.plugins.kotlin.android) apply false
    alias(kif.plugins.compose.mp) apply false
    alias(kif.plugins.compose.compiler) apply false
    alias(kif.plugins.android.library) apply false
}

// Consumers substitute these coordinates with the projects of this build
// (includeBuild) or resolve them from a Maven repository.
val kifcmpVersion = kif.versions.kifcmp.get()

allprojects {
    group = "io.github.volkovsavsa.kifcmp"
    version = kifcmpVersion
}

subprojects {
    apply(plugin = "maven-publish")
}
