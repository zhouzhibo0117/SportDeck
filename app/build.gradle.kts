plugins { id("com.android.application") version "8.7.3" }
val motionAssets = layout.buildDirectory.dir("generated/clubMotion")
val compileClubMotion by tasks.registering(Exec::class) {
    inputs.dir(rootProject.file("tools/motion"))
    outputs.dir(motionAssets)
    commandLine("node", rootProject.file("tools/motion/compile.cjs"), motionAssets.get().asFile)
}
android {
    sourceSets["main"].assets.srcDir(motionAssets)
    androidResources.noCompress += "motion"
    namespace = "tv.sportdeck"
    compileSdk = 35
    defaultConfig {
        applicationId = "tv.sportdeck.live"
        minSdk = 23
        targetSdk = 35
        versionCode = 54
        versionName = "1.2.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}
dependencies { implementation(project(":core")) }
tasks.named("preBuild").configure { dependsOn(compileClubMotion) }
