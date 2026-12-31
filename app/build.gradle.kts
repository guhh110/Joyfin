plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}
val releaseSigning = listOf(
    "JOYFIN_KEYSTORE_PATH", "JOYFIN_STORE_PASSWORD", "JOYFIN_KEY_ALIAS", "JOYFIN_KEY_PASSWORD",
).associateWith { providers.environmentVariable(it).orNull }
require(releaseSigning.values.none { !it.isNullOrBlank() } || releaseSigning.values.all { !it.isNullOrBlank() }) {
    "Release signing requires all four JOYFIN signing environment variables"
}
android {
    namespace = "com.guhh.joyfin"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.guhh.joyfin"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    signingConfigs {
        if (releaseSigning.values.all { !it.isNullOrBlank() }) {
            create("release") {
                storeFile = file(requireNotNull(releaseSigning["JOYFIN_KEYSTORE_PATH"]))
                storePassword = releaseSigning["JOYFIN_STORE_PASSWORD"]
                keyAlias = releaseSigning["JOYFIN_KEY_ALIAS"]
                keyPassword = releaseSigning["JOYFIN_KEY_PASSWORD"]
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        if (providers.gradleProperty("joyfin.releaseCheck").isPresent) {
            create("releaseCheck") {
                initWith(getByName("release"))
                applicationIdSuffix = ".releasecheck"
                matchingFallbacks += "release"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(libs.jellyfin)
    implementation(libs.slf4j)
    runtimeOnly(libs.slf4j.nop)
    implementation(libs.serialization.json)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.hls)
    implementation(libs.media3.compose)
    implementation(libs.media3.ui)
    implementation(libs.media3.effect)
    implementation(libs.libass.media)
    implementation(libs.libass.kt)
    implementation(libs.datastore)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.lifecycle.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.navigation)
    implementation(libs.androidx.navigation.runtime)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.androidx.hilt.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.coroutines.core)
    implementation(libs.serialization.core)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.compose.test)
    debugImplementation(libs.androidx.compose.test.manifest)
}
