plugins {
    alias(libs.plugins.reporadar.android.library)
    alias(libs.plugins.reporadar.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "dev.mayurjain.reporadar.core.database"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(project(":core:model"))
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.paging)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.paging.testing)
}
