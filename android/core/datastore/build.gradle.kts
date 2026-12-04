plugins {
    id("deshbujhi.android.library")
    id("deshbujhi.hilt")
}

android {
    namespace = "com.smartlab.deshbujhi.core.datastore"
}

dependencies {
    implementation(project(":core:network"))

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
}
