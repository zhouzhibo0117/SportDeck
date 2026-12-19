plugins { `java-library` }
java { sourceCompatibility = JavaVersion.VERSION_1_8; targetCompatibility = JavaVersion.VERSION_1_8 }
dependencies {
    val localJar = providers.environmentVariable("JSON_JAR").orNull
    val parser: Any = if (localJar == null) "org.json:json:20250107" else files(localJar)
    compileOnly(parser)
    testImplementation(parser)
}
val scenarios by tasks.registering(JavaExec::class) {
    dependsOn(tasks.testClasses)
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("tv.sportdeck.Scenarios")
    workingDir = rootDir
}
tasks.test { dependsOn(scenarios) }
