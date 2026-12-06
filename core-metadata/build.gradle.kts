plugins {
    alias(bacabarengx.plugins.android.library)
    alias(bacabarengx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "bacabareng.core.metadata"
}

dependencies {
    implementation(projects.sourceApi)

    implementation(libs.bundles.serialization)
}
