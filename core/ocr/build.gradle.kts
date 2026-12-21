plugins {
    alias(libs.plugins.foodbill.android.library)
    alias(libs.plugins.foodbill.hilt)
}

android {
    namespace = "com.example.foodbill.core.ocr"
    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.tesseract4android)
}
