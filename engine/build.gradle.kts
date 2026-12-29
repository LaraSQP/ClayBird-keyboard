plugins {
    id("org.jetbrains.kotlin.jvm")
    application
}


application {
    // Used by the app build to turn data/words-en.txt into the binary index.
    mainClass.set("com.sqp.claybird.engine.IndexBuilderKt")
}

java {
    // The app runs this code on Android, so keep the bytecode level the app uses.
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
    // The tests read the real word list from the repository's data/ folder.
    systemProperty("claybird.dataDir", rootProject.file("data").absolutePath)
}
