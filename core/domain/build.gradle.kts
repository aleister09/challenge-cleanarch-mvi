plugins {
    alias(libs.plugins.challenge.jvm.library)
}

dependencies {
    // The repository contracts expose Flow.
    api(libs.kotlinx.coroutines.core)
    // Only the @Inject annotation, so that Hilt can create the use cases.
    implementation(libs.javax.inject)

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
}
