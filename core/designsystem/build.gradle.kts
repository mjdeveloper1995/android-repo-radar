plugins {
    alias(libs.plugins.reporadar.android.library)
    alias(libs.plugins.reporadar.android.compose)
}

android {
    namespace = "dev.mayurjain.reporadar.core.designsystem"
}

dependencies {
    api(project(":core:domain"))
    api(libs.coil.compose)
}
