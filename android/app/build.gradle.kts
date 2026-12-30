/*
 * Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem
 * Copyright (C) 2026 Shriradhakrishnasharnam Informatics
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * See LICENSE for full AGPLv3 terms and NOTICE for trademark & commercial licensing.
 */

import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

fun readGeckoViewVersion(): String {
    val toml = rootProject.file("gradle/libs.versions.toml").readText()
    val match = Regex("""^geckoview\s*=\s*"([^"]+)"""", RegexOption.MULTILINE).find(toml)
    return match?.groupValues?.get(1) ?: "162.0.20261218144139"
}

fun computeVersionCode(geckoVersion: String): Int {
    val parts = geckoVersion.split(".")
    val major = parts.getOrNull(0)?.toIntOrNull() ?: 162
    val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val stamp = parts.getOrNull(2).orEmpty()
    val year = stamp.take(4).toIntOrNull() ?: 2026
    val month = stamp.drop(4).take(2).toIntOrNull() ?: 12
    val day = stamp.drop(6).take(2).toIntOrNull() ?: 18
    val dayOrdinal = ((year - 2024).coerceAtLeast(0) * 372) + (month - 1).coerceIn(0, 11) * 31 + day.coerceIn(1, 31)
    return (major * 100_000) + (minor * 10_000) + dayOrdinal
}

val geckoViewVersion = readGeckoViewVersion()
val appVersionName = (project.findProperty("appVersionName") as? String)?.takeIf { it.isNotBlank() } ?: geckoViewVersion
val appVersionCode = (project.findProperty("appVersionCode") as? String)?.toIntOrNull() ?: computeVersionCode(geckoViewVersion)

val releaseKeystorePath = System.getenv("KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
val hasReleaseSigning = releaseKeystorePath != null && File(releaseKeystorePath).exists()

android {
    namespace = "in.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni"
    compileSdk = 37

    defaultConfig {
        applicationId = "in.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "GECKOVIEW_VERSION", "\"$geckoViewVersion\"")
        buildConfigField("String", "GITHUB_REPO", "\"shriradhakrishnasharnam-informatics/shriradhakrishna-anveshaka-agni\"")
        buildConfigField("String", "OFFICIAL_PORTAL", "\"https://shriradhakrishnasharnam-informatics.github.io/\"")
        buildConfigField("String", "SARVAM_URL", "\"https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-sarvam/\"")
        buildConfigField("String", "SOURCE_URL", "\"https://github.com/shriradhakrishnasharnam-informatics/shriradhakrishna-anveshaka-agni\"")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = File(releaseKeystorePath!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD").orEmpty()
                keyAlias = System.getenv("KEY_ALIAS").orEmpty()
                keyPassword = System.getenv("KEY_PASSWORD").orEmpty()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ""
            versionNameSuffix = "-debug"
        }
    }

    splits {
        abi {
            isEnable = (project.findProperty("enableAbiSplits") as? String)?.toBoolean() ?: true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.mozilla.geckoview)

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
