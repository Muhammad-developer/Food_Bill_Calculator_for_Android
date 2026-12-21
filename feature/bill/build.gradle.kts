plugins {
    alias(libs.plugins.foodbill.android.feature)
}

android {
    namespace = "com.example.foodbill.feature.bill"
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
}
