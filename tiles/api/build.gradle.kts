plugins {
    alias(libs.plugins.android.library)
}

// The library an app adds to put content on its Tile. It has no dependencies, on purpose:
// it goes inside other people's apps.
android {
    namespace = "org.cobogos.tiles"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
