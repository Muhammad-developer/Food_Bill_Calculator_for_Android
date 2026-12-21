import com.android.build.api.dsl.ApplicationExtension
import com.example.foodbill.buildlogic.AndroidSdk
import com.example.foodbill.buildlogic.configureKotlinAndroid
import com.example.foodbill.buildlogic.libs
import com.example.foodbill.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-application"))
        pluginManager.apply(libs.pluginId("kotlin-android"))

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            defaultConfig.targetSdk = AndroidSdk.TARGET
        }
    }
}
