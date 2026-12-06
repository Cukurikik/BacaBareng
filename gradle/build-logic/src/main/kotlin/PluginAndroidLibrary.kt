import bacabareng.gradle.extensions.alias
import bacabareng.gradle.extensions.bacabarengx
import bacabareng.gradle.extensions.libs
import bacabareng.gradle.extensions.plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

@Suppress("UNUSED")
class PluginAndroidLibrary : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        plugins {
            alias(libs.plugins.android.library)
            alias(bacabarengx.plugins.android.base)
        }
    }
}
