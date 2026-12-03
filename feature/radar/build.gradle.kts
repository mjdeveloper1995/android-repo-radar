plugins {
    alias(libs.plugins.reporadar.android.feature)
}

android {
    namespace = "dev.mayurjain.reporadar.feature.radar"
}

dependencies {
    implementation(libs.androidx.activity.compose)
}
