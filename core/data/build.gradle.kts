plugins {
    alias(libs.plugins.reporadar.android.library)
    alias(libs.plugins.reporadar.hilt)
}

android {
    namespace = "dev.mayurjain.reporadar.core.data"
}

dependencies {
    api(project(":core:domain"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(project(":core:testing"))
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.paging.testing)
}
