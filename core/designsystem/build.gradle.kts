plugins {
    alias(libs.plugins.challenge.android.library)
    alias(libs.plugins.challenge.android.compose)
}

android {
    namespace = "com.aleister09.challenge.core.designsystem"
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
