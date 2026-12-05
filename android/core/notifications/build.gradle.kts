plugins {
    id("deshbujhi.android.library")
    id("deshbujhi.hilt")
}

android {
    namespace = "com.smartlab.deshbujhi.core.notifications"
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
