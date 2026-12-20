plugins { id("com.android.application") version "8.7.3" }
android {
    namespace = "tv.sportdeck"
    compileSdk = 35
    defaultConfig {
        applicationId = "tv.sportdeck.live"
        minSdk = 23
        targetSdk = 35
        versionCode = 38
        versionName = "0.12.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}
dependencies { implementation(project(":core")) }
