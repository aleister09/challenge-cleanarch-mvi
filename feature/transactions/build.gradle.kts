plugins {
    alias(libs.plugins.challenge.android.feature)
}

android {
    namespace = "com.aleister09.challenge.feature.transactions"
}

dependencies {
    testImplementation(testFixtures(project(":core:data")))
}

// UserIsolationTest reads the demo data, so a change in it must run the test again.
tasks.withType<Test>().configureEach {
    inputs.dir("../../core/data/src/main/assets")
        .withPropertyName("bankAssets")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
