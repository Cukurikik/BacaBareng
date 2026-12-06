dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../libs.versions.toml"))
        }
        create("bacabarengx") {
            from(files("../bacabareng.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
