plugins {
    id("deshbujhi.android.application")
    id("deshbujhi.android.compose")
    id("deshbujhi.hilt")
    id("deshbujhi.serialization")
}

// The live API address is set per machine or in CI: -Pdeshbujhi.apiBaseUrl=https://...
val releaseApiBaseUrl = providers.gradleProperty("deshbujhi.apiBaseUrl").getOrElse("https://api.deshbujhi.invalid/")

// The OAuth "Web application" client ID of the Google Cloud project. It is public,
// not a secret. Blank hides Google sign-in.
val googleWebClientId = providers.gradleProperty("deshbujhi.googleWebClientId").getOrElse("")

// The address of the "android" project in our own error tracker (GlitchTip). Like the
// client ID it is not a secret. Blank sends no crash reports: -Pdeshbujhi.sentryDsn=https://...
val sentryDsn = providers.gradleProperty("deshbujhi.sentryDsn").getOrElse("")

android {
    namespace = "com.smartlab.deshbujhi"

    defaultConfig {
        applicationId = "com.smartlab.deshbujhi"
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        buildConfigField("String", "SENTRY_DSN", "\"$sentryDsn\"")
    }

    androidResources {
        // Only the two languages the app is written in; library strings in others are dropped.
        localeFilters += listOf("bn", "en")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            // The API on the development PC, reached over "adb reverse tcp:8080 tcp:8080".
            buildConfigField("String", "API_BASE_URL", "\"http://127.0.0.1:8080/\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiBaseUrl\"")
        }
    }

    packaging {
        resources.excludes += setOf(
            "META-INF/{AL2.0,LGPL2.1}",
            "META-INF/*.version",
            "kotlin/**",
            "DebugProbesKt.bin",
        )
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:datastore"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:home"))
    implementation(project(":feature:round"))
    implementation(project(":feature:classroom"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:social"))
    implementation(project(":feature:start"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.json)
    // Only the core: crashes and errors, without the extras that add size.
    implementation(libs.sentry.android.core)
}
