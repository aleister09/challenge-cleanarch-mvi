plugins {
    alias(libs.plugins.challenge.android.library)
}

android {
    namespace = "com.aleister09.challenge.core.data"
}

dependencies {
    implementation(project(":core:domain"))

    testImplementation(project(":core:testing"))
}
