plugins {
    alias(libs.plugins.foodbill.android.library)
    alias(libs.plugins.foodbill.hilt)
}

android {
    namespace = "com.example.foodbill.core.report"
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.androidx.core.ktx)
}
