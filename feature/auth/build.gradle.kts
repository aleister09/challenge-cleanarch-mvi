plugins {
    alias(libs.plugins.challenge.android.feature)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.aleister09.challenge.feature.auth"
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
}
