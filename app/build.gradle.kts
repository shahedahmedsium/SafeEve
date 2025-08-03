plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.safeeve"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.safeeve"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    //new
    implementation("com.google.android.libraries.places:places:3.3.0")
    implementation("com.google.maps.android:android-maps-utils:3.4.0")

    implementation("com.google.android.gms:play-services-maps:18.1.0")
    implementation("com.google.android.gms:play-services-location:21.0.1")
    implementation("com.google.android.libraries.places:places:3.2.0")

    implementation("com.google.code.gson:gson:2.10.1")

    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)

    implementation("com.google.android.libraries.places:places:3.1.0")
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation("com.google.android.gms:play-services-location:21.0.1")
    // Your original dependencies (unchanged)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.firebase.auth)

    // NEWLY ADDED DEPENDENCY FOR FIRESTORE
    implementation(libs.firebase.firestore)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // Newly added dependencies
    implementation(libs.play.services.maps)       // Google Maps
    implementation(libs.play.services.location)  // Location Services
    implementation(libs.dexter)                  // Permissions helper
    implementation("com.google.android.material:material:1.12.0")  // or latest version

    // Note: If you get "Could not find" errors for the libs.* references,
    // you'll need to add them to your libs.versions.toml file as shown below
}