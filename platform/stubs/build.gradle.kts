plugins {
    alias(libs.plugins.android.library)
}

// The parts of the platform that the public SDK leaves out, with only what Home calls. Nothing here
// goes into an app: on the phone, the platform's own classes answer. See platform/README.md.
android {
    namespace = "org.cobogos.platform.stubs"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 31
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
