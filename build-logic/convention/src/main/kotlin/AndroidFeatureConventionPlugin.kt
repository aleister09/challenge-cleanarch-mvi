import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.project

/** Presentation modules see the domain, the design system and MVI, but never :core:data. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("challenge.android.library")
        pluginManager.apply("challenge.android.compose")
        pluginManager.apply("challenge.hilt")

        dependencies {
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:domain"))
            add("implementation", project(":core:mvi"))
            add("testImplementation", project(":core:testing"))
        }
    }
}
