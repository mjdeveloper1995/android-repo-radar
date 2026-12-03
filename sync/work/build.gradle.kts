plugins {
    alias(libs.plugins.reporadar.android.library)
    alias(libs.plugins.reporadar.hilt)
}

android {
    namespace = "dev.mayurjain.reporadar.sync"
}

dependencies {
    implementation(project(":core:domain"))
    api(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.core.ktx)

    testImplementation(project(":core:testing"))
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.work.testing)
}
