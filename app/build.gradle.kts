plugins { id("com.android.application") version "8.7.3" }
android {
    namespace = "tv.sportdeck"
    compileSdk = 35
    defaultConfig {
        applicationId = "tv.sportdeck.live.beta"
        minSdk = 23
        targetSdk = 35
        versionCode = 30
        versionName = "1.2.0-beta.2"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}
dependencies { implementation(project(":core")) }
