import bacabareng.gradle.extensions.alias
import bacabareng.gradle.extensions.libs
import bacabareng.gradle.extensions.bacabarengx
import bacabareng.gradle.extensions.plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

@Suppress("UNUSED")
class PluginAndroidTest : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        plugins {
            alias(libs.plugins.android.test)
            alias(bacabarengx.plugins.android.base)
        }
    }
}
