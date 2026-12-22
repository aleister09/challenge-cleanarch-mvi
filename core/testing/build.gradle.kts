plugins {
    alias(libs.plugins.challenge.jvm.library)
}

dependencies {
    api(project(":core:domain"))
    // MainDispatcherRule is a JUnit rule that takes a TestDispatcher.
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
}
