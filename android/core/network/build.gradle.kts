plugins {
    id("deshbujhi.android.library")
    id("deshbujhi.hilt")
    id("deshbujhi.serialization")
}

android {
    namespace = "com.smartlab.deshbujhi.core.network"
}

dependencies {
    implementation(project(":core:model"))

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
}
