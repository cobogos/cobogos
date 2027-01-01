plugins {
    alias(libs.plugins.android.application)
}

// One small app for each Tile Template, so that the pictures of the website show Home with apps that have
// something to say. The name is what Home writes on the Tile.
val apps = mapOf(
    "icon" to "Notes",
    "count" to "Mail",
    "text" to "Chat",
    "value" to "Kitchen",
    "image" to "Album",
    "media" to "Radio",
    "progress" to "Delivery",
    "list" to "Agenda",
)

android {
    namespace = "org.cobogos.demo"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "org.cobogos.demo"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1"
    }
    flavorDimensions += "template"
    productFlavors {
        apps.forEach { (template, name) ->
            create(template) {
                applicationIdSuffix = ".$template"
                manifestPlaceholders["name"] = name
                manifestPlaceholders["template"] = template
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    implementation(project(":tiles:api"))
}
