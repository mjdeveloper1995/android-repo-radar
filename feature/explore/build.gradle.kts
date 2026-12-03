plugins {
    alias(libs.plugins.reporadar.android.feature)
}

android {
    namespace = "dev.mayurjain.reporadar.feature.explore"
}

dependencies {
    implementation(libs.androidx.paging.compose)
    testImplementation(libs.androidx.paging.testing)
}
