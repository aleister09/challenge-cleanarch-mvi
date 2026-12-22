plugins {
    alias(libs.plugins.challenge.android.application)
    alias(libs.plugins.challenge.android.compose)
    alias(libs.plugins.challenge.hilt)
}

android {
    namespace = "com.aleister09.challenge"

    defaultConfig {
        applicationId = "com.aleister09.challenge"
        versionCode = 1
        versionName = "1.0.0"
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:transactions"))

    implementation(libs.androidx.activity.compose)
}
