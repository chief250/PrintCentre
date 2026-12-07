plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.a24rp00603_exam"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.a24rp00603_exam"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // TEST ONLY: plain HTTP while AwardSpace serves a mismatched TLS certificate.
        // Restore HTTPS after a valid certificate is installed for this hostname.
        buildConfigField("String", "API_BASE_URL", "\"http://petersprintcentre.atwebpages.com/api/\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
