plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "org.cobogos.sample"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "org.cobogos.sample"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1"
    }
    buildFeatures {
        compose = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":brise:library"))
    implementation(project(":tiles:api"))
    implementation(libs.activity.compose)
}
