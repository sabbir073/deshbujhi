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

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlinx.coroutines.test)
}
