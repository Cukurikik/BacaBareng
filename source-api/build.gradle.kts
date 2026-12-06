plugins {
    alias(bacabarengx.plugins.android.library)
    alias(bacabarengx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.bacabareng.app.source"

    defaultConfig {
        consumerProguardFiles("consumer-proguard.pro")
    }
}

dependencies {
    implementation(projects.core.common)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.injekt)
    implementation(libs.rxJava)
    implementation(libs.jsoup)

    implementation(libs.androidx.preference)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.runtime)
}
