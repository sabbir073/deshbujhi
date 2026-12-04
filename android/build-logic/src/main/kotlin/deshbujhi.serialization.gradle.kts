plugins {
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    "implementation"(catalog.findLibrary("kotlinx-serialization-json").get())
}
