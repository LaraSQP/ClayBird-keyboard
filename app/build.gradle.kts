import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// The app's version. Change it here only: it is shown in the settings screen and is part of the APK file name
// (ClayBird.v<version>.apk). Raise versionCode by 1 every time versionName changes.
val appVersionName = "0.9.5"
val appVersionCode = 16

android {
    namespace = "com.sqp.claybird"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sqp.claybird"
        minSdk = 36
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    // A fixed, throwaway debug key (not a secret: the password is "android") so every debug build, from Android Studio
    // or from GitHub, has the same signature and can be installed over the previous one without uninstalling first.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    // Release signing: your own private key, kept out of git. If keystore.properties exists in the project folder
    // the release build is signed with it; otherwise it stays unsigned.
    val keystoreFile = rootProject.file("keystore.properties")
    if (keystoreFile.exists()) {
        val keys = Properties().apply { keystoreFile.inputStream().use { load(it) } }
        signingConfigs.create("release") {
            storeFile = rootProject.file(keys.getProperty("storeFile"))
            storePassword = keys.getProperty("storePassword")
            keyAlias = keys.getProperty("keyAlias")
            keyPassword = keys.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystoreFile.exists()) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
}

dependencies {
    implementation(project(":engine"))
}

// --- Word index: data/words-en.txt -> assets/words-en.idx, on every build. SCOWL is not involved. ---
val indexTool by configurations.creating

dependencies {
    indexTool(project(":engine"))
}

abstract class BuildWordIndex @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val words: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val capitalize: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val licenseFile: RegularFileProperty
    @get:Classpath abstract val toolClasspath: ConfigurableFileCollection
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun run() {
        val out = outputDir.get().asFile
        out.mkdirs()
        exec.javaexec {
            classpath = toolClasspath
            mainClass.set("com.sqp.claybird.engine.IndexBuilderKt")
            args(words.get().asFile.absolutePath, File(out, "words-en.idx").absolutePath)
        }
        capitalize.get().asFile.copyTo(File(out, "capitalize-en.txt"), overwrite = true)
        // The MIT license text shown by "Licenses and credits" in the settings screen, copied so it cannot drift.
        licenseFile.get().asFile.copyTo(File(out, "LICENSE.txt"), overwrite = true)
    }
}

androidComponents {
    onVariants { variant ->
        // The APK file name carries the version: ClayBird.v<version>.apk (debug and release alike; they sit in different folders).
        // (outputFileName is not in AGP's public API yet, hence the cast; if an AGP upgrade breaks it, use base.archivesName instead.)
        variant.outputs.forEach { (it as com.android.build.api.variant.impl.VariantOutputImpl).outputFileName.set("ClayBird.v$appVersionName.apk") }
        val task = tasks.register<BuildWordIndex>("buildWordIndex${variant.name.replaceFirstChar { it.uppercase() }}") {
            words.set(rootProject.layout.projectDirectory.file("data/words-en.txt"))
            capitalize.set(rootProject.layout.projectDirectory.file("data/capitalize-en.txt"))
            licenseFile.set(rootProject.layout.projectDirectory.file("LICENSE"))
            toolClasspath.from(indexTool)
        }
        variant.sources.assets?.addGeneratedSourceDirectory(task, BuildWordIndex::outputDir)
    }
}
