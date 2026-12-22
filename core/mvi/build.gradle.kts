plugins {
    alias(libs.plugins.challenge.android.library)
}

android {
    namespace = "com.aleister09.challenge.core.mvi"
}

dependencies {
    // MviViewModel exposes ViewModel, StateFlow and Flow.
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
}
