import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension

plugins {
    id("org.jetbrains.kotlin.plugin.compose")
}

pluginManager.withPlugin("com.android.application") {
    extensions.configure<ApplicationExtension> { buildFeatures { compose = true } }
}
pluginManager.withPlugin("com.android.library") {
    extensions.configure<LibraryExtension> { buildFeatures { compose = true } }
}

dependencies {
    "implementation"(platform(catalog.findLibrary("compose-bom").get()))
    "implementation"(catalog.findLibrary("compose-ui").get())
    "implementation"(catalog.findLibrary("compose-foundation").get())
    "implementation"(catalog.findLibrary("compose-material3").get())
    "implementation"(catalog.findLibrary("compose-ui-tooling-preview").get())
    "debugImplementation"(catalog.findLibrary("compose-ui-tooling").get())
}
