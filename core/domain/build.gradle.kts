plugins {
    alias(libs.plugins.challenge.jvm.library)
}

dependencies {
    // The repository contracts expose Flow.
    api(libs.kotlinx.coroutines.core)
}
