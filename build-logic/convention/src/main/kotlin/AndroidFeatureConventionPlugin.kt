import com.example.foodbill.buildlogic.library
import com.example.foodbill.buildlogic.libs
import com.example.foodbill.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("foodbill-android-library"))
        pluginManager.apply(libs.pluginId("foodbill-android-compose"))
        pluginManager.apply(libs.pluginId("foodbill-hilt"))

        dependencies {
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:designsystem"))
            add("implementation", libs.library("androidx-hilt-navigation-compose"))
            add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
            add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
        }
    }
}
