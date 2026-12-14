import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing: keystore.properties next to settings.gradle.kts (never committed) with
// storeFile, storePassword, keyAlias, keyPassword. Without it a release build is signed with
// the debug key, which is fine for trying the app but cannot update a Play or GitHub install.
val releaseKey = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f ->
    Properties().apply { f.inputStream().use { load(it) } }
}

android {
    namespace = "tv.matchday.camera"
    compileSdk = 36

    defaultConfig {
        applicationId = "tv.matchday.camera"
        minSdk = 26
        targetSdk = 36
        versionCode = 43
        versionName = "1.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseKey != null) create("release") {
            storeFile = file(releaseKey.getProperty("storeFile"))
            storePassword = releaseKey.getProperty("storePassword")
            keyAlias = releaseKey.getProperty("keyAlias")
            keyPassword = releaseKey.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.github.pedroSG94.RootEncoder:library:2.8.2") {
        // WHIP (WebRTC) is not used; it brings Bouncy Castle, whose trust-all TLS classes
        // Play's security scan flags.
        exclude(group = "com.github.pedroSG94.RootEncoder", module = "whip")
        exclude(group = "org.bouncycastle")
    }
    implementation("io.github.thibaultbee.srtdroid:srtdroid-core:1.9.5")
    implementation("org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    testImplementation("junit:junit:4.13.2")
    // the real org.json for unit tests (android.jar has only stubs)
    testImplementation("org.json:json:20240303")
    // on a device or emulator: the network search for the Control Center (NsdManager)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
