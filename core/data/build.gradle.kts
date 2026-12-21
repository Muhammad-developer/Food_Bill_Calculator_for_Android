plugins {
    alias(libs.plugins.foodbill.android.library)
    alias(libs.plugins.foodbill.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "com.example.foodbill.core.data"
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
