plugins {
    id("com.android.application")
    id("kotlin-android")
    id("kotlin-kapt")
    id("kotlinx-serialization")
    id("androidx.baselineprofile")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    defaultConfig {
        versionCode = 252
        versionName = "1.17.0" // Always remember to update Cores Tag!
        applicationId = "com.octopus.emulator"
    }

    sourceSets {
        getByName("main") {
            val coreJniDirs =
                listOf(
                    "../lemuroid-cores/lemuroid_core_mgba/src/main/jniLibs",
                    "../lemuroid-cores/lemuroid_core_melonds/src/main/jniLibs",
                    "../lemuroid-cores/lemuroid_core_desmume/src/main/jniLibs",
                ).map { file(it) }.filter { it.exists() }

            if (coreJniDirs.isNotEmpty()) {
                jniLibs.srcDirs(coreJniDirs)
            }
        }
    }

    packagingOptions {
        jniLibs {
            // Stripping created some issues with some libretro cores
            keepDebugSymbols += setOf("*/*/*_libretro_android.so")
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf("META-INF/DEPENDENCIES", "META-INF/library_release.kotlin_module")
        }
    }

    signingConfigs {
        maybeCreate("debug").apply {
            storeFile = file("$rootDir/debug.keystore")
        }

        maybeCreate("release").apply {
            val envKeystorePath = System.getenv("OCTOPUS_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
            storeFile = if (envKeystorePath != null) file(envKeystorePath) else file("$rootDir/release.jks")
            keyAlias = System.getenv("OCTOPUS_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "lemuroid"
            storePassword = System.getenv("OCTOPUS_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() } ?: "lemuroid"
            keyPassword = System.getenv("OCTOPUS_KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: "lemuroid"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            signingConfig = signingConfigs["release"]
            proguardFiles(getDefaultProguardFile("proguard-android.txt"), "proguard-rules.pro")
        }
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-DEBUG"
        }
    }

    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation", "EnsureInitializerMetadata")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }
    namespace = "com.octopus.emulator"
}

tasks.register("assembleFreeDebug") {
    group = "build"
    description = "Assembles the standalone Octopus Emulator debug APK."
    dependsOn("assembleDebug")
}

tasks.register("assembleFreeRelease") {
    group = "build"
    description = "Assembles the standalone Octopus Emulator release APK."
    dependsOn("assembleRelease")
}

dependencies {
    implementation(project(":retrograde-util"))
    implementation(project(":retrograde-app-shared"))
    implementation(project(":lemuroid-metadata-libretro-db"))
    implementation(project(":lemuroid-touchinput"))
    implementation(project(":lemuroid-app-ext-free"))

    "baselineProfile"(project(":baselineprofile"))
    implementation(deps.libs.androidx.profileInstaller)

    implementation(deps.libs.androidx.navigation.compose)
    implementation(deps.libs.material)
    implementation(deps.libs.coil.coil)
    implementation(deps.libs.coil.coilCompose)
    implementation(deps.libs.androidx.appcompat.constraintLayout)
    implementation(deps.libs.androidx.activity.activity)
    implementation(deps.libs.androidx.activity.activityKtx)
    implementation(deps.libs.androidx.activity.compose)
    implementation(deps.libs.androidx.appcompat.appcompat)
    implementation(deps.libs.androidx.preferences.preferencesKtx)
    implementation(deps.libs.arch.work.runtime)
    implementation(deps.libs.arch.work.runtimeKtx)
    implementation(deps.libs.androidx.lifecycle.commonJava8)
    implementation(deps.libs.androidx.lifecycle.runtime)
    implementation(deps.libs.androidx.lifecycle.runtimeCompose)
    implementation(deps.libs.androidx.lifecycle.reactiveStreams)

    kapt(deps.libs.androidx.lifecycle.processor)

    implementation(deps.libs.androidx.appcompat.recyclerView)
    implementation(deps.libs.androidx.paging.common)
    implementation(deps.libs.androidx.paging.runtime)
    implementation(deps.libs.androidx.room.common)
    implementation(deps.libs.androidx.room.runtime)
    implementation(deps.libs.androidx.room.ktx)
    implementation(deps.libs.dagger.android.core)
    implementation(deps.libs.dagger.android.support)
    implementation(deps.libs.dagger.core)
    implementation(deps.libs.kotlinxCoroutinesAndroid)
    implementation(deps.libs.okHttp3)
    implementation(deps.libs.okio)
    implementation(deps.libs.retrofit)
    implementation(deps.libs.flowPreferences)
    implementation(deps.libs.guava)
    implementation(deps.libs.androidx.documentfile)
    implementation(deps.libs.harmony)
    implementation(deps.libs.startup)
    implementation(deps.libs.kotlin.serialization)
    implementation(deps.libs.kotlin.serializationJson)

    implementation(platform(deps.libs.androidx.compose.composeBom))
    implementation(deps.libs.androidx.compose.material3)
    implementation(deps.libs.androidx.compose.material3WindowSizeClass)
    implementation(deps.libs.androidx.compose.constraintLayout)
    debugImplementation(deps.libs.androidx.compose.tooling)
    implementation(deps.libs.androidx.compose.toolingPreview)
    implementation(deps.libs.androidx.compose.extendedIcons)
    implementation(deps.libs.androidx.paging.compose)
    implementation(deps.libs.androidx.lifecycle.viewModelCompose)

    implementation(deps.libs.composeSettings.diskStorage)
    implementation(deps.libs.composeSettings.memoryStorage)

    implementation(project(":libretrodroid"))

    kapt(deps.libs.dagger.android.processor)
    kapt(deps.libs.dagger.compiler)
}
