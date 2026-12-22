plugins {
    alias(libs.plugins.challenge.android.application)
    alias(libs.plugins.challenge.android.compose)
    alias(libs.plugins.challenge.hilt)
}

android {
    namespace = "com.aleister09.challenge"

    defaultConfig {
        applicationId = "com.aleister09.challenge"
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "com.aleister09.challenge.HiltTestRunner"
    }

    buildTypes {
        release {
            // Shrinks and obfuscates the code with R8, and removes unused resources.
            optimization.enable = true
            // The debug key only makes the APK of this demo installable. A published app needs its own private key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:mvi"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:transactions"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    testImplementation(project(":core:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)

    // Declares the empty activity where the tests draw a screen. It has to be in the app, not in the test APK.
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    androidTestImplementation(project(":core:testing"))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.truth)
    kspAndroidTest(libs.hilt.compiler)
}

// LayersTest reads the code of the features, so a change in it must run the test again.
tasks.withType<Test>().configureEach {
    inputs.files(fileTree("../feature") { include("*/src/main/**/*.kt") })
        .withPropertyName("featureSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
