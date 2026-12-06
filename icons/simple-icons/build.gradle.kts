plugins {
    alias(bacabarengx.plugins.android.library)
    alias(bacabarengx.plugins.compose)

    alias(bacabarengx.plugins.spotless)

    alias(libs.plugins.valkyrie)
}

android {
    namespace = "bacabareng.icons.simpleicons"
}

spotless {
    format("svg") {
        target("src/**/*.svg")
        trimTrailingWhitespace()
        endWithNewline()
    }
}

valkyrie {
    packageName = "bacabareng.icons.simpleicons"
    generateAtSync = true

    imageVector {
        suppressUnusedReceiverWarning = true
    }

    iconPack {
        name = "SimpleIcons"
        targetSourceSet = "main"
    }
}

dependencies {
    api(libs.androidx.compose.ui)
}
