plugins {
    id("deshbujhi.android.library")
    id("deshbujhi.android.compose")
    id("deshbujhi.hilt")
}

android {
    namespace = "com.smartlab.deshbujhi.feature.classroom"
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlinx.coroutines.test)
}
