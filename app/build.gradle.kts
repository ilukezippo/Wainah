plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val renderShots = System.getenv("WAINAH_SHOTS") == "1"

android {
    applicationVariants.all {
        outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName = "Wainah-v${versionName}.apk"
        }
    }
    namespace = "com.ilukezippo.wainah"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.ilukezippo.wainah"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"
    }
    signingConfigs {
        create("release") {
            val ks = System.getenv("WAINAH_KEYSTORE") ?: (project.findProperty("wainahKeystore") as String?)
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("WAINAH_KEY_PASS") ?: project.findProperty("wainahKeyPass") as String?
                keyAlias = "wainah"
                keyPassword = storePassword
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    androidResources { generateLocaleConfig = true }
    if (renderShots) sourceSets["test"].apply { java.srcDir("src/testShots/java"); resources.srcDir("src/testShots/resources") }
    testOptions {
        unitTests.isReturnDefaultValues = true
        unitTests.isIncludeAndroidResources = true
        // Screenshots for the README and website: WAINAH_SHOTS=1 gradle :app:testDebugUnitTest --tests "*StoreShots*"
        unitTests.all { it.systemProperty("roborazzi.test.record", "true"); it.maxHeapSize = "3g" }
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.appcompat)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.navigation.compose)
    implementation(libs.datastore)
    implementation(libs.work)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons)
    implementation(libs.compose.tooling.preview)
    implementation(libs.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.jsoup)
    implementation(libs.serialization.json)
    implementation(libs.coil.compose)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.mockwebserver)
    // Screenshot tools (large downloads) only when rendering screenshots: WAINAH_SHOTS=1.
    if (renderShots) {
        testImplementation("org.robolectric:robolectric:4.14.1")
        testImplementation("androidx.work:work-testing:2.10.0")
        testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.43.0")
        testImplementation("io.github.takahirom.roborazzi:roborazzi:1.43.0")
        testImplementation("androidx.compose.ui:ui-test-junit4")
        debugImplementation("androidx.compose.ui:ui-test-manifest")
    }
}
