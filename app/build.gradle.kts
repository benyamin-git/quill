import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// The release version comes from -PquillVersion (default 0.1.0). A leading
// "v" is accepted so a tag can be passed directly.
val quillVersionName = providers.gradleProperty("quillVersion")
    .getOrElse("0.1.0")
    .removePrefix("v")
val quillVersionParts = quillVersionName.split(".")
require(quillVersionParts.size == 3) {
    "quillVersion must be MAJOR.MINOR.PATCH, got '$quillVersionName'"
}
val (quillMajor, quillMinor, quillPatch) = quillVersionParts.map { part ->
    part.toIntOrNull() ?: throw GradleException(
        "quillVersion parts must be numbers, got '$quillVersionName'",
    )
}
require(quillMajor in 0..99 && quillMinor in 0..99 && quillPatch in 0..99) {
    "quillVersion major, minor and patch must be 0..99, got '$quillVersionName'"
}
val quillVersionCode = quillMajor * 10000 + quillMinor * 100 + quillPatch

// Signing material lives at the repo root and is gitignored; without it the
// release build is unsigned and packageReleaseApk refuses to publish it.
// Read through a provider so the configuration cache tracks the file's
// presence and contents; a plain java.io read would not be invalidated.
val keystorePropertiesText = providers
    .fileContents(rootProject.layout.projectDirectory.file("keystore.properties"))
    .asText
    .orNull
val keystoreProperties = Properties().apply {
    if (keystorePropertiesText != null) load(keystorePropertiesText.reader())
}
val hasReleaseSigning = keystorePropertiesText != null
if (hasReleaseSigning) {
    val required = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    val missing = required.filter { keystoreProperties.getProperty(it).isNullOrBlank() }
    require(missing.isEmpty()) {
        "keystore.properties is missing ${missing.joinToString()}"
    }
}

android {
    namespace = "com.benyamin.quill"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.benyamin.quill"
        minSdk = 36
        targetSdk = 36
        versionCode = quillVersionCode
        versionName = quillVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))

    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.haze)
    implementation(libs.haze.blur)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)

    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}

// ---------------------------------------------------------------------------
// Release packaging
// ---------------------------------------------------------------------------

val releaseApkDir = layout.buildDirectory.dir("outputs/apk/release").get().asFile
val distDir = rootProject.layout.projectDirectory.dir("dist").asFile

/**
 * Copies the signed release APK to dist/Quill-v<version>.apk.
 *
 * The versioned name is the deliverable convention: every APK sent to the
 * user carries the version it was built from.
 */
tasks.register("packageReleaseApk") {
    group = "release"
    description = "Copies the signed release APK to dist/Quill-v$quillVersionName.apk."
    dependsOn("assembleRelease")

    // Copy the script values into locals so the action below does not capture
    // the build script, which the configuration cache cannot serialize.
    val versionName = quillVersionName
    val signingConfigured = hasReleaseSigning
    val apkDir = releaseApkDir
    val outputFile = File(distDir, "Quill-v$versionName.apk")

    doLast {
        if (!signingConfigured) {
            throw GradleException(
                "Release signing is not configured. Create keystore.properties at the " +
                    "repo root (see keystore.properties.example and README.md).",
            )
        }
        val apks = apkDir
            .listFiles { file -> file.isFile && file.extension == "apk" }
            .orEmpty()
        val apk = apks.firstOrNull { it.name == "app-release.apk" }
            ?: throw GradleException(
                "No signed release APK in $apkDir. Found: " +
                    apks.joinToString { it.name }.ifEmpty { "nothing" },
            )
        outputFile.parentFile.mkdirs()
        apk.copyTo(outputFile, overwrite = true)
        println("Packaged ${outputFile.name} (${outputFile.length()} bytes)")
    }
}
