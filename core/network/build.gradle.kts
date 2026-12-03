import java.util.Properties

plugins {
    alias(libs.plugins.reporadar.android.library)
    alias(libs.plugins.reporadar.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Optional: put `github.token=...` in local.properties to get 5,000 requests/hour instead of 60.
// It never leaves your machine: local.properties is git-ignored.
val githubToken: String = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}.getProperty("github.token", "")

android {
    namespace = "dev.mayurjain.reporadar.core.network"
    buildFeatures.buildConfig = true
    defaultConfig {
        buildConfigField("String", "GITHUB_TOKEN", "\"$githubToken\"")
    }
}

dependencies {
    api(project(":core:model"))
    api(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.okhttp.mockwebserver)
}
