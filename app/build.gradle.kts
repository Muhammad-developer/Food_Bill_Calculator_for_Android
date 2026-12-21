plugins {
    alias(libs.plugins.foodbill.android.application)
    alias(libs.plugins.foodbill.android.compose)
    alias(libs.plugins.foodbill.hilt)
}

android {
    namespace = "com.example.foodbill"

    defaultConfig {
        applicationId = "com.example.foobillcalculator"
        versionCode = 2
        versionName = "2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(projects.core.domain)
    implementation(projects.core.data)
    implementation(projects.core.ocr)
    implementation(projects.core.report)
    implementation(projects.core.designsystem)
    implementation(projects.feature.bill)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
}
