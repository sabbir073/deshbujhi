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
    implementation(project(":core:model"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.firebase.messaging)

    testImplementation(libs.kotlinx.coroutines.test)
}
