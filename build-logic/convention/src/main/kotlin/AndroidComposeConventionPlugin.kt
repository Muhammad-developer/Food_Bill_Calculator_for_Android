import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.example.foodbill.buildlogic.configureAndroidCompose
import com.example.foodbill.buildlogic.libs
import com.example.foodbill.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.findByType
import org.gradle.kotlin.dsl.getByType

class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-compose"))

        val extension = extensions.findByType<ApplicationExtension>()
            ?: extensions.getByType<LibraryExtension>()
        configureAndroidCompose(extension)
    }
}
