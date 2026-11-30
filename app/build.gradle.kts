plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}


// Supply release signing values through local Gradle properties or environment
// variables. Keep the keystore and credentials out of version control.
val releaseStoreFile = providers.gradleProperty("NEUROCARDIA_RELEASE_STORE_FILE")
    .orElse(providers.environmentVariable("NEUROCARDIA_RELEASE_STORE_FILE")).orNull
val releaseStorePassword = providers.gradleProperty("NEUROCARDIA_RELEASE_STORE_PASSWORD")
    .orElse(providers.environmentVariable("NEUROCARDIA_RELEASE_STORE_PASSWORD")).orNull
val releaseKeyAlias = providers.gradleProperty("NEUROCARDIA_RELEASE_KEY_ALIAS")
    .orElse(providers.environmentVariable("NEUROCARDIA_RELEASE_KEY_ALIAS")).orNull
val releaseKeyPassword = providers.gradleProperty("NEUROCARDIA_RELEASE_KEY_PASSWORD")
    .orElse(providers.environmentVariable("NEUROCARDIA_RELEASE_KEY_PASSWORD")).orNull
val hasReleaseSigning = listOf(
    releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.simoesctt.neurocardia"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.simoesctt.neurocardia"
        minSdk = 26
        targetSdk = 34
        versionCode = 10
        versionName = "0.7.3"
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":io"))
    implementation(project(":dsp"))
    implementation(project(":engine"))
    implementation(project(":batch"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.documentfile)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
