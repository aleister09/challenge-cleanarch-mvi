plugins {
    alias(libs.plugins.challenge.android.library)
    alias(libs.plugins.challenge.hilt)
}

android {
    namespace = "com.aleister09.challenge.core.data"
}

dependencies {
    implementation(project(":core:domain"))

    testImplementation(project(":core:testing"))
}
