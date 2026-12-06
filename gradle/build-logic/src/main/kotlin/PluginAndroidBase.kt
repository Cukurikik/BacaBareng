import com.android.build.api.dsl.ApplicationDefaultConfig
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.CompileOptions
import com.android.build.api.dsl.DefaultConfig
import bacabareng.gradle.configurations.configureKotlin
import bacabareng.gradle.extensions.android
import bacabareng.gradle.extensions.configureTest
import bacabareng.gradle.extensions.coreLibraryDesugaring
import bacabareng.gradle.extensions.libs
import bacabareng.gradle.extensions.bacabarengx
import bacabareng.gradle.extensions.release
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

@Suppress("UNUSED")
class PluginAndroidBase : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        configureKotlin()
        configureTest()

        android {
            defaultConfig {
                minSdk = bacabarengx.versions.android.sdk.min.get().toInt()
                if (this is ApplicationDefaultConfig) {
                    targetSdk = bacabarengx.versions.android.sdk.target.get().toInt()
                }

                ndkVersion = bacabarengx.versions.android.ndk.get()
            }

            compileSdk {
                version = release(bacabarengx.versions.android.sdk.compile)
            }

            compileOptions {
                isCoreLibraryDesugaringEnabled = true
            }
        }

        dependencies {
            coreLibraryDesugaring(libs.android.desugar)
        }
    }
}

private fun CommonExtension.defaultConfig(block: DefaultConfig.() -> Unit) {
    defaultConfig.apply(block)
}

private fun CommonExtension.compileOptions(block: CompileOptions.() -> Unit) {
    compileOptions.apply(block)
}
