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

// ColorResourcesTest reads the XML colors, so a change in them must run the test again.
tasks.withType<Test>().configureEach {
    inputs.files(fileTree("src/main/res") { include("values*/colors.xml") })
        .withPropertyName("colorResources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
