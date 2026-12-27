plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.moseteyt.wifigone"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.moseteyt.wifigone"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
    }

    // Reproducible, tracker-free APK: do not embed the dependency list encrypted for Google.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

// The app itself has no dependencies; these are only for the tests.
dependencies {
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
