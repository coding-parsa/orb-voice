import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.codingparsa.orb"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    ndkVersion = "27.0.12077973"

    defaultConfig {
        applicationId = "io.github.codingparsa.orb"
        minSdk = 26
        targetSdk = 36
        versionCode = 15
        versionName = "0.3.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            // Include both 64-bit and 32-bit ARM so the APK installs on phones whose
            // Android userspace is 32-bit only (arm64-v8a devices pick arm64 first).
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DANDROID_STL=none",
                    // Link every native library with 16 KB ELF segment alignment so the APK
                    // installs and runs on Android 15+ devices using 16 KB memory pages.
                    "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON",
                )
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            freeCompilerArgs.addAll("-Xjvm-default=all")
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/*.kotlin_module",
            )
        }
    }

    signingConfigs {
        getByName("debug") {
            // Emit JAR (v1) as well as v2/v3 signatures. v1 keeps older third-party
            // package analyzers/installers happy; v2/v3 cover the whole APK on Android 8+.
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
        create("prerelease") {
            // Public pre-release signing key committed to the repo so CI builds update each other.
            // This is NOT a production key; configure a private keystore before any store release.
            storeFile = rootProject.file("keystore/orb-prerelease.jks")
            storePassword = "orbprerelease"
            keyAlias = "orb"
            keyPassword = "orbprerelease"
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // Distributed v0.2+ artifacts are non-debuggable, minified builds signed with the
            // committed pre-release key (faster Compose/ART execution than the debuggable CI build).
            signingConfig = signingConfigs.getByName("prerelease")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = false
        unitTests.all {
            val nativeLib = System.getenv("ORB_NATIVE_LIB").orEmpty()
            val modelDir = System.getenv("ORB_TEST_MODEL_DIR").orEmpty()
            val requireNative = System.getenv("ORB_REQUIRE_NATIVE") == "true"
            it.systemProperty("orb.native.lib", nativeLib)
            it.systemProperty("orb.test.model.dir", modelDir)
            it.systemProperty("orb.require.native", requireNative.toString())
            it.inputs.property("orb.native.lib", nativeLib)
            it.inputs.property("orb.test.model.dir", modelDir)
            it.inputs.property("orb.require.native", requireNative.toString())
            it.maxHeapSize = "1g"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250107")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}
