plugins {
    alias(libs.plugins.challenge.android.library)
    alias(libs.plugins.challenge.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.aleister09.challenge.core.data"

    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // The features test against the real data layer.
    testFixtures.enable = true
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.kotlinx.serialization.json)

    testFixturesImplementation(project(":core:domain"))

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.truth)
}

// The tests read the JSON files, so a change in them must run the tests again.
tasks.withType<Test>().configureEach {
    inputs.dir("src/main/assets")
        .withPropertyName("bankAssets")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
