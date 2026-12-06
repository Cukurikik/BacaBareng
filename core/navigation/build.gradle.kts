plugins {
    alias(bacabarengx.plugins.android.library)
    alias(bacabarengx.plugins.compose)
    alias(bacabarengx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "bacabareng.core.navigation"
}

dependencies {
    implementation(projects.presentationCore)
    implementation(libs.bundles.androidx.navigation3)

    api(libs.composeMaterialMotion)
    api(libs.androidx.compose.ui)
}
