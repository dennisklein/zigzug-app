plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// The release key is not in the repository. A build without it gives an unsigned release APK.
val releaseKeystore = providers.environmentVariable("ZIGZUG_KEYSTORE")
val releasePassword = providers.environmentVariable("ZIGZUG_KEYSTORE_PASSWORD")

android {
    namespace = "io.github.dennisklein.zigzug"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.dennisklein.zigzug"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"
    }

    signingConfigs {
        if (releaseKeystore.isPresent) {
            create("release") {
                storeFile = file(releaseKeystore.get())
                storePassword = releasePassword.get()
                keyAlias = "zigzug"
                keyPassword = releasePassword.get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        localeFilters += listOf("en", "de")
    }

    // The app gives the print files to its users: tokens/print/* becomes assets/print/*.
    sourceSets["main"].assets.directories.add("../tokens")

    testOptions.unitTests {
        isIncludeAndroidResources = true
        all {
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            it.systemProperty("zigzug.screenshots", providers.gradleProperty("screenshots").getOrElse(""))
        }
    }

    lint {
        warningsAsErrors = true
        // The symbols are long paths by design. New library versions must not break old builds.
        disable += setOf("VectorPath", "GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core)

    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
