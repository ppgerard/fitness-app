import java.util.Properties

plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Written by tools/create-signing-key.sh, never in the repo. Without it only the debug app can be built.
val signingFile = file("keystore.properties")

android {
    namespace = "io.github.ppgerard.mevsme"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "io.github.ppgerard.mevsme" // permanent: with another one, the phone sees a new, empty app
        minSdk = 26
        targetSdk = 36
        versionCode = 20
        versionName = "0.15.0"
        // The map is code for each kind of processor: the phones, and the virtual phone of the computer.
        ndk.abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
    }

    sourceSets {
        named("main") {
            manifest.srcFile("src/AndroidManifest.xml")
            kotlin.directories += "src/kotlin"
            res.directories += "src/res"
            assets.directories += "src/assets"
        }
        named("test") {
            kotlin.directories += "tests/kotlin"
            resources.directories += "tests/resources"
        }
        // The upgrade test reads the schema of every past version of the database.
        named("debug") {
            assets.directories += "schemas"
        }
    }

    if (signingFile.exists()) {
        val key = Properties().apply { signingFile.inputStream().use { load(it) } }
        signingConfigs.create("release") {
            storeFile = file(key.getProperty("storeFile"))
            storePassword = key.getProperty("storePassword")
            keyAlias = key.getProperty("keyAlias")
            keyPassword = key.getProperty("storePassword")
        }
    }

    buildTypes {
        // A second app on the phone, with its own data, to try things without touching the real one.
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "MeVsMe debug")
            resValue("bool", "automatic_import", "true")
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            resValue("string", "app_name", "MeVsMe")
            // Off until the app signs in on the page of the website: a typed key is only for one's own app (decision 0008).
            resValue("bool", "automatic_import", "false")
        }
        // A version not accepted yet, as fast as the real one, next to it on the phone and with its own data.
        create("preview") {
            signingConfig = signingConfigs.findByName("release")
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-test"
            resValue("string", "app_name", "MeVsMe test")
            resValue("bool", "automatic_import", "true")
        }
    }

    buildFeatures {
        compose = true
        resValues = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Compressed in the APK, unpacked when installed: a third of the size to download.
    packaging.jniLibs.useLegacyPackaging = true
    testOptions.unitTests.isIncludeAndroidResources = true
}

room3 {
    schemaDirectory("$projectDir/schemas")
}
// A new schema is written before the upgrade test packs the schemas.
tasks.matching { it.name == "mergeDebugAssets" }.configureEach { dependsOn("copyRoomSchemas") }

// An unsigned release APK cannot be installed: stop with the reason instead of building one.
tasks.matching { it.name in setOf("packageRelease", "packagePreview") }.configureEach {
    val signingReady = signingFile.exists()
    doFirst { check(signingReady) { "No keystore.properties: see docs/howto/build.md" } }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.navigation.compose)
    implementation(libs.reorderable)
    implementation(libs.room.runtime)
    implementation(libs.sqlite.framework)
    implementation(libs.maplibre)
    implementation(libs.okhttp) // the one of the map, to change how it asks for the map
    ksp(libs.room.compiler)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.room.testing)
}

// The test classes do not depend on each other. Three at the same time go over the 4 GB of tools/build.sh.
tasks.withType<Test>().configureEach { maxParallelForks = 2 }
