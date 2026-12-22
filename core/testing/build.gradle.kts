plugins {
    alias(libs.plugins.challenge.jvm.library)
}

dependencies {
    api(project(":core:domain"))
}
