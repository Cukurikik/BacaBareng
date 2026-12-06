plugins {
    alias(bacabarengx.plugins.android.library)
    alias(bacabarengx.plugins.spotless)

    alias(libs.plugins.metro)
}

android {
    namespace = "bacabareng.core.metro"
}

dependencies {
    implementation(libs.metro.runtime)
}
