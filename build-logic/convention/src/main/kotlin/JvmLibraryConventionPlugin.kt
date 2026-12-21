import com.example.foodbill.buildlogic.configureKotlinJvm
import com.example.foodbill.buildlogic.library
import com.example.foodbill.buildlogic.libs
import com.example.foodbill.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-jvm"))
        configureKotlinJvm()

        dependencies {
            add("testImplementation", libs.library("junit"))
        }
    }
}
