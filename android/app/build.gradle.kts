import groovy.json.JsonSlurper
import java.util.Properties

plugins {
    id("deshbujhi.android.application")
    id("deshbujhi.android.compose")
    id("deshbujhi.hilt")
    id("deshbujhi.serialization")
}

// The live API address is set per machine or in CI: -Pdeshbujhi.apiBaseUrl=https://...
val releaseApiBaseUrl = providers.gradleProperty("deshbujhi.apiBaseUrl").getOrElse("https://api.deshbujhi.invalid/")

// Debug builds talk to the development PC unless told otherwise, for a test server
// without a domain: -Pdeshbujhi.debugApiBaseUrl=http://<ip>:8480/
val debugApiBaseUrl = providers.gradleProperty("deshbujhi.debugApiBaseUrl").getOrElse("http://127.0.0.1:8080/")

// The OAuth "Web application" client ID of the Google Cloud project. It is public,
// not a secret. Blank hides Google sign-in.
val googleWebClientId = providers.gradleProperty("deshbujhi.googleWebClientId").getOrElse("")

// The address of the "android" project in our own error tracker (GlitchTip). Like the
// client ID it is not a secret. Blank sends no crash reports: -Pdeshbujhi.sentryDsn=https://...
val sentryDsn = providers.gradleProperty("deshbujhi.sentryDsn").getOrElse("")

// The version players see. Play needs a number that grows with every upload; it is
// worked out from the name, so the two can never disagree: 1.4.2 becomes 10402.
val appVersionName = "0.3.0"
val appVersionCode = appVersionName.split(".").map(String::toInt).let { (major, minor, patch) ->
    require(minor < 100 && patch < 100) { "minor and patch must stay under 100" }
    major * 10_000 + minor * 100 + patch
}

// The key that signs an upload to Play lives outside Git, in android/keystore.properties:
//   storeFile=/path/to/upload.jks, storePassword=..., keyAlias=..., keyPassword=...
// Without the file the release is built unsigned, which is enough to check that it builds.
val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use(::load) }

// The Firebase project that delivers pushes is described by app/google-services.json, which
// the Firebase console hands out and which stays outside Git. Its values are public ones.
// Without the file the app builds as before and simply takes no pushes.
val firebaseFile = file("google-services.json")

/** The values of the Firebase app registered for [applicationId], blank when there is none. */
fun firebaseValues(applicationId: String): Map<String, String> {
    val blank = mapOf("FIREBASE_PROJECT_ID" to "", "FIREBASE_APP_ID" to "", "FIREBASE_API_KEY" to "", "FIREBASE_SENDER_ID" to "")
    if (!firebaseFile.exists()) return blank
    @Suppress("UNCHECKED_CAST")
    val root = JsonSlurper().parse(firebaseFile) as Map<String, Any?>
    val project = root["project_info"] as Map<String, Any?>
    val client = (root["client"] as List<Map<String, Any?>>).firstOrNull { entry ->
        val info = entry["client_info"] as Map<String, Any?>
        (info["android_client_info"] as Map<String, Any?>)["package_name"] == applicationId
    } ?: return blank
    val apiKey = (client["api_key"] as List<Map<String, Any?>>).first()["current_key"]
    return mapOf(
        "FIREBASE_PROJECT_ID" to project["project_id"].toString(),
        "FIREBASE_APP_ID" to (client["client_info"] as Map<String, Any?>)["mobilesdk_app_id"].toString(),
        "FIREBASE_API_KEY" to apiKey.toString(),
        "FIREBASE_SENDER_ID" to project["project_number"].toString(),
    )
}

android {
    namespace = "com.smartlab.deshbujhi"

    defaultConfig {
        applicationId = "com.smartlab.deshbujhi"
        versionCode = appVersionCode
        versionName = appVersionName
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

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            // The API on the development PC, reached over "adb reverse tcp:8080 tcp:8080".
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
            firebaseValues("com.smartlab.deshbujhi.debug").forEach { (name, value) -> buildConfigField("String", name, "\"$value\"") }
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiBaseUrl\"")
            firebaseValues("com.smartlab.deshbujhi").forEach { (name, value) -> buildConfigField("String", name, "\"$value\"") }
            signingConfig = signingConfigs.findByName("release")
        }
    }

    bundle {
        // Both languages travel with every install, so switching language in the app needs no download.
        language {
            enableSplit = false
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
    implementation(project(":core:notifications"))
    implementation(project(":feature:home"))
    implementation(project(":feature:map"))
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
