plugins {
    id("deshbujhi.android.library")
    id("deshbujhi.android.compose")
}

android {
    namespace = "com.smartlab.deshbujhi.core.designsystem"
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.zxing.core)
    implementation(libs.play.services.code.scanner)
}
