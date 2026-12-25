plugins {
    id("deshbujhi.android.library")
    id("deshbujhi.hilt")
    id("deshbujhi.serialization")
}

android {
    namespace = "com.smartlab.deshbujhi.core.data"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:datastore"))

    implementation(libs.kotlinx.coroutines.android)
}
