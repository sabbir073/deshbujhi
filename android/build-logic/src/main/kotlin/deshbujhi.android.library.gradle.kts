plugins {
    id("com.android.library")
}

android {
    compileSdk {
        version = release(ProjectDefaults.COMPILE_SDK) { minorApiLevel = ProjectDefaults.COMPILE_SDK_MINOR }
    }

    defaultConfig {
        minSdk = ProjectDefaults.MIN_SDK
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = ProjectDefaults.javaVersion
        targetCompatibility = ProjectDefaults.javaVersion
    }
}

dependencies {
    "testImplementation"(catalog.findLibrary("junit").get())
}
