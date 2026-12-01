plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "de.fodrive.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "de.fodrive.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
        manifestPlaceholders["appLabel"] = "@string/app_name"
    }

    // "full" = mit Android-Auto-Dashboard, "lite" = reine Handy-App ohne Android Auto.
    // Lite hat eine eigene Paket-ID und kann daher parallel zur Full-Version installiert werden.
    flavorDimensions += "dist"
    productFlavors {
        create("full") {
            dimension = "dist"
        }
        create("lite") {
            dimension = "dist"
            applicationIdSuffix = ".lite"
            versionNameSuffix = "-lite"
            manifestPlaceholders["appLabel"] = "FoDrive Lite"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Private App: zum einfachen Installieren per adb mit dem Debug-Key signiert
            signingConfig = signingConfigs.getByName("debug")
        }
        // Test-Version, die parallel zur normalen App installiert werden kann (eigene Paket-ID, kein Signaturkonflikt)
        create("beta") {
            initWith(getByName("release"))
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            manifestPlaceholders["appLabel"] = "FoDrive Beta"
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    // Android Auto – nur in der privaten Variante "full"
    "fullImplementation"("androidx.car.app:app:1.4.0")
}
