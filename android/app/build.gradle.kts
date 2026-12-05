plugins {
    id("com.android.application")
}

android {
    namespace = "com.leadora.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.leadora.app"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    val keystorePath = System.getenv("LEADORA_KEYSTORE_PATH")
    val keystorePassword = System.getenv("LEADORA_KEYSTORE_PASSWORD")
    val keyAlias = System.getenv("LEADORA_KEY_ALIAS")
    val keyPassword = System.getenv("LEADORA_KEY_PASSWORD")
    val signingValues = listOf(keystorePath, keystorePassword, keyAlias, keyPassword)
    if (signingValues.any { !it.isNullOrBlank() } && signingValues.any { it.isNullOrBlank() }) {
        throw GradleException("Set all LEADORA_KEYSTORE_* and LEADORA_KEY_* variables to enable release signing.")
    }

    signingConfigs {
        if (!keystorePath.isNullOrBlank()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = keystorePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        release {
            if (!keystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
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
}

dependencies {
    implementation("com.google.androidbrowserhelper:androidbrowserhelper:2.6.2")
}
