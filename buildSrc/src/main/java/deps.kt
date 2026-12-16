/* ktlint-disable no-multi-spaces max-line-length */
object deps {
    object android {
        const val targetSdkVersion  = 35
        const val compileSdkVersion = 35
        const val minSdkVersion     = 23
        const val buildToolsVersion = "34.0.0"
    }

    object versions {
        const val dagger          = "2.19"
        const val kotlin          = "2.0.21"
        const val okHttp          = "4.9.1"
        const val retrofit        = "2.9.0"
        const val work            = "2.9.0"
        const val navigation      = "2.8.5"
        const val lifecycle       = "2.8.7"
        const val paging          = "3.3.5"
        const val room            = "2.6.1"
        const val serialization   = "1.2.2"
        const val fragment        = "1.8.5"
        const val activity        = "1.9.3"
        const val libretrodroid   = "0.14.0"
        const val composeBom      = "2025.05.00"
        const val material3       = "1.4.0-alpha15"
        const val padkit          = "1.0.0-beta1"
    }

    object libs {
        object androidx {
            object appcompat {
                const val appcompat = "androidx.appcompat:appcompat:1.7.0"
                const val recyclerView = "androidx.recyclerview:recyclerview:1.3.2"
                const val constraintLayout = "androidx.constraintlayout:constraintlayout:2.1.4"
            }
            object ktx {
                const val core = "androidx.core:core-ktx:1.15.0"
                const val coreKtx = "androidx.core:core-ktx:1.15.0"
                const val collection = "androidx.collection:collection-ktx:1.4.5"
            }
            object lifecycle {
                const val commonJava8 = "androidx.lifecycle:lifecycle-common-java8:${versions.lifecycle}"
                const val processor = "androidx.lifecycle:lifecycle-compiler:${versions.lifecycle}"
                const val runtime = "androidx.lifecycle:lifecycle-runtime-ktx:${versions.lifecycle}"
                const val runtimeCompose = "androidx.lifecycle:lifecycle-runtime-compose:${versions.lifecycle}"
                const val reactiveStreams = "androidx.lifecycle:lifecycle-reactivestreams-ktx:${versions.lifecycle}"
                const val viewModelCompose = "androidx.lifecycle:lifecycle-viewmodel-compose:${versions.lifecycle}"
            }
            object preferences {
                const val preferencesKtx = "androidx.preference:preference-ktx:1.2.1"
            }
            object paging {
                const val common = "androidx.paging:paging-common:${versions.paging}"
                const val runtime = "androidx.paging:paging-runtime:${versions.paging}"
                const val compose = "androidx.paging:paging-compose:${versions.paging}"
            }
            object navigation {
                const val compose = "androidx.navigation:navigation-compose:${versions.navigation}"
            }
            object room {
                const val common = "androidx.room:room-common:${versions.room}"
                const val compiler = "androidx.room:room-compiler:${versions.room}"
                const val runtime = "androidx.room:room-runtime:${versions.room}"
                const val paging = "androidx.room:room-paging:${versions.room}"
                const val ktx = "androidx.room:room-ktx:${versions.room}"
            }
            object fragment {
                const val fragment = "androidx.fragment:fragment:${versions.fragment}"
                const val ktx = "androidx.fragment:fragment-ktx:${versions.fragment}"
            }
            const val documentfile = "androidx.documentfile:documentfile:1.0.1"
            object activity {
                const val activity = "androidx.activity:activity:${versions.activity}"
                const val activityKtx = "androidx.activity:activity-ktx:${versions.activity}"
                const val compose = "androidx.activity:activity-compose:${versions.activity}"
            }
            object compose {
                const val composeBom = "androidx.compose:compose-bom:${versions.composeBom}"
                const val material3 = "androidx.compose.material3:material3:${versions.material3}"
                const val material3WindowSizeClass = "androidx.compose.material3:material3-window-size-class"
                const val extendedIcons = "androidx.compose.material:material-icons-extended"
                const val tooling = "androidx.compose.ui:ui-tooling"
                const val toolingPreview = "androidx.compose.ui:ui-tooling-preview"
                const val geometry = "androidx.compose.ui:ui-geometry"
                const val runtime = "androidx.compose.runtime:runtime"
                const val constraintLayout = "androidx.constraintlayout:constraintlayout-compose:1.1.0"
                const val unit = "androidx.compose.ui:ui-unit-android"
                const val ui = "androidx.compose.ui:ui"
            }
            const val profileInstaller = "androidx.profileinstaller:profileinstaller:1.4.1"
        }
        object arch {
            object work {
                const val runtime = "androidx.work:work-runtime:${versions.work}"
                const val runtimeKtx = "androidx.work:work-runtime-ktx:${versions.work}"
            }
        }
        object dagger {
            const val core = "com.google.dagger:dagger:${versions.dagger}"
            const val compiler = "com.google.dagger:dagger-compiler:${versions.dagger}"
            object android {
                const val core = "com.google.dagger:dagger-android:${versions.dagger}"
                const val processor = "com.google.dagger:dagger-android-processor:${versions.dagger}"
                const val support = "com.google.dagger:dagger-android-support:${versions.dagger}"
            }
        }
        object kotlin {
            const val stdlib = "stdlib"
            const val serialization = "org.jetbrains.kotlinx:kotlinx-serialization-core:${versions.serialization}"
            const val serializationJson = "org.jetbrains.kotlinx:kotlinx-serialization-json:${versions.serialization}"
        }
        object coil {
            const val coil = "io.coil-kt:coil:2.7.0"
            const val coilCompose = "io.coil-kt:coil-compose:2.7.0"
        }

        object composeSettings {
            const val diskStorage = "com.github.alorma:compose-settings-storage-disk:2.0.0"
            const val memoryStorage = "com.github.alorma:compose-settings-storage-memory:2.0.0"
        }

        const val kotlinxCoroutinesAndroid = "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0"
        const val okio                     = "com.squareup.okio:okio:2.10.0"
        const val okHttp3                  = "com.squareup.okhttp3:okhttp:${versions.okHttp}"
        const val retrofit                 = "com.squareup.retrofit2:retrofit:${versions.retrofit}"
        const val flowPreferences          = "com.fredporciuncula:flow-preferences:1.8.0"
        const val timber                   = "com.jakewharton.timber:timber:5.0.1"
        const val material                 = "com.google.android.material:material:1.12.0"
        const val guava                    = "com.google.guava:guava:30.1.1-android"
        const val harmony                  = "com.frybits.harmony:harmony:1.1.9"
        const val startup                  = "androidx.startup:startup-runtime:1.2.0"
        const val collectionsImmutable     = "org.jetbrains.kotlinx:kotlinx-collections-immutable:0.3.8"
        const val padkit                   = "io.github.swordfish90:padkit:${versions.padkit}"
        const val libretrodroid            = "com.github.Swordfish90:LibretroDroid:${versions.libretrodroid}"
    }

    object plugins {
        const val android = "com.android.tools.build:gradle:8.4.0"
        const val kotlinGradlePlugin = "org.jetbrains.kotlin:kotlin-gradle-plugin:${versions.kotlin}"
    }
}
