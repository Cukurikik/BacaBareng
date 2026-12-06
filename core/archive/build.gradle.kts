plugins {
    alias(bacabarengx.plugins.android.library)
    alias(bacabarengx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "bacabareng.core.archive"
}

dependencies {
    implementation(libs.jsoup)
    implementation(libs.archive)
    implementation(libs.unifile)
}
