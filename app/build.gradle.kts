plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
android {
    namespace = "dev.quill.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.quill.app"
        minSdk = 26; targetSdk = 35
        versionCode = 2; versionName = "0.2.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    // Signing key comes from the environment (GitHub secrets), never from the repository.
    // Without it the debug key signs BOTH debug and release, so the release APK is always installable.
    val keyFile = System.getenv("KEYSTORE_FILE")
    val haveKey = keyFile != null && file(keyFile).exists()
    signingConfigs {
        if (haveKey) create("fixed") {
            storeFile = file(keyFile!!)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }
    buildTypes {
        debug { if (haveKey) signingConfig = signingConfigs.getByName("fixed") }
        release {
            signingConfig = if (haveKey) signingConfigs.getByName("fixed") else signingConfigs.getByName("debug")
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    lint { abortOnError = false; checkReleaseBuilds = false }
    dependenciesInfo { includeInApk = false; includeInBundle = false }
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
dependencies {
    val room = "2.6.1"
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    testImplementation("junit:junit:4.13.2")
}
