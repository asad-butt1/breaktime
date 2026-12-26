plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

android {
    namespace = "com.asad.breaktime"
    // Paparazzi (store screenshots) can only render up to API 35, so its CI job passes -PscreenshotSdk=35.
    compileSdk = (findProperty("screenshotSdk") as String?)?.toInt() ?: 36

    defaultConfig {
        applicationId = "com.asad.breaktime"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "1.1.1"

        // AdMob. The App ID is always the real BreakTime one (it only identifies the app).
        // The ad unit is Google's TEST unit unless USE_REAL_ADS is true, so testers never
        // see or click real ads. Flip USE_REAL_ADS to true only for the public production release.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3984378567292938~4464314911"
        val useRealAds = false
        // Launch build: no ads at all. Turn on (with useRealAds = true) in a later update,
        // and update the "Contains ads" answer in Play Console at the same time.
        buildConfigField("boolean", "ADS_ENABLED", "false")
        val adUnit = if (useRealAds) "ca-app-pub-3984378567292938/5077403488" else "ca-app-pub-3940256099942544/1033173712"
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$adUnit\"")

        // PostHog project key (public by design, it only lets the app send events). Empty = analytics off.
        buildConfigField("String", "POSTHOG_KEY", "\"phc_tPToDreN8eg95LJGmvz3oKd9UoXmqn4koQ2bwHAQpV9S\"")
    }

    // Release signing comes from environment variables (set as GitHub secrets in CI).
    val keystorePath = System.getenv("BT_KEYSTORE_PATH")
    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("BT_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("BT_KEY_ALIAS")
                keyPassword = System.getenv("BT_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
            // R8 shrinks and obfuscates the release build (Google Play asks for this).
            // The mapping file is packed into the .aab, so Play can still read crash reports.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("com.android.billingclient:billing:8.0.0")
    implementation("com.google.android.play:review:2.0.2")
    // The ads SDK pulls in an old androidx.fragment (1.1.0) that Play flags as outdated.
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    implementation("com.google.android.ump:user-messaging-platform:3.1.0")
    implementation("com.posthog:posthog-android:3.77.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
