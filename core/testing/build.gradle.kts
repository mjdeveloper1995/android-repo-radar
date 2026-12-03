plugins {
    alias(libs.plugins.reporadar.android.library)
}

android {
    namespace = "dev.mayurjain.reporadar.core.testing"
}

dependencies {
    api(project(":core:domain"))
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
}
