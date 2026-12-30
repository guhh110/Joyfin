buildscript {
    dependencies {
        // AGP 9.0–9.5 constrains KSP; use KSP2 with the current Kotlin toolchain.
        classpath("com.google.devtools.ksp:symbol-processing-gradle-plugin") {
            version { strictly(libs.versions.ksp.get()) }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
