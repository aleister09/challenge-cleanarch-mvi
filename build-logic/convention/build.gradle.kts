plugins {
    `kotlin-dsl`
    alias(libs.plugins.ktlint)
}

group = "com.aleister09.challenge.buildlogic"

ktlint {
    version = libs.versions.ktlint
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.ktlint.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "challenge.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "challenge.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "challenge.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "challenge.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("hilt") {
            id = "challenge.hilt"
            implementationClass = "HiltConventionPlugin"
        }
        register("jvmLibrary") {
            id = "challenge.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
        register("ktlint") {
            id = "challenge.ktlint"
            implementationClass = "KtlintConventionPlugin"
        }
    }
}
