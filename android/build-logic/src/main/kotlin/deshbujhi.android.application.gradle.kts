plugins {
    id("com.android.application")
}

android {
    compileSdk {
        version = release(ProjectDefaults.COMPILE_SDK) { minorApiLevel = ProjectDefaults.COMPILE_SDK_MINOR }
    }

    defaultConfig {
        minSdk = ProjectDefaults.MIN_SDK
        targetSdk = ProjectDefaults.TARGET_SDK
    }

    compileOptions {
        sourceCompatibility = ProjectDefaults.javaVersion
        targetCompatibility = ProjectDefaults.javaVersion
    }
}
