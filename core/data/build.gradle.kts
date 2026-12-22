plugins {
    alias(libs.plugins.challenge.android.library)
    alias(libs.plugins.challenge.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.aleister09.challenge.core.data"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
