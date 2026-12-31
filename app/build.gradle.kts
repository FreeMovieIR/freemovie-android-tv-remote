import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}

android {
    namespace = "ir.freemovie.remote"
    compileSdk = 36

    defaultConfig {
        applicationId = "ir.freemovie.remote"
        minSdk = 24
        targetSdk = 34
        versionCode = 3
        versionName = "0.3.0"
    }

    signingConfigs {
        val keystorePath = localProps.getProperty("REMOTE_KEYSTORE_PATH") ?: System.getenv("REMOTE_KEYSTORE_PATH")
        val keystoreFile = keystorePath?.takeIf { it.isNotBlank() }?.let { file(it) }
        if (keystoreFile != null && keystoreFile.isFile) {
            create("remoteRelease") {
                storeFile = keystoreFile
                storePassword = localProps.getProperty("REMOTE_KEYSTORE_PASSWORD") ?: System.getenv("REMOTE_KEYSTORE_PASSWORD")
                keyAlias = localProps.getProperty("REMOTE_KEY_ALIAS") ?: System.getenv("REMOTE_KEY_ALIAS")
                keyPassword = localProps.getProperty("REMOTE_KEY_PASSWORD") ?: System.getenv("REMOTE_KEY_PASSWORD")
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
            signingConfigs.findByName("remoteRelease")?.let {
                signingConfig = it
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.zxing.embedded)

    testImplementation(libs.junit)
}
