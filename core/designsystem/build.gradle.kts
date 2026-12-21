plugins {
    alias(libs.plugins.foodbill.android.library)
    alias(libs.plugins.foodbill.android.compose)
}

android {
    namespace = "com.example.foodbill.core.designsystem"
}

dependencies {
    api(projects.core.domain)
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)
}
