plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.smartsave.contacts"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.smartsave.contacts"
        minSdk = 26
        targetSdk = 35
        versionCode = 4
        versionName = "1.1.1"

    }

    // Release signing is optional at configuration time: without the RELEASE_* properties
    // (e.g. a fresh clone or CI) debug builds and unit tests must still work, instead of
    // failing with "null cannot be cast to String" before any task runs.
    val releaseStoreFile = project.findProperty("RELEASE_STORE_FILE") as String?
    val hasReleaseSigning = releaseStoreFile != null && rootProject.file(releaseStoreFile).exists()
    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile!!)
                storePassword = project.findProperty("RELEASE_STORE_PASSWORD") as String?
                keyAlias = project.findProperty("RELEASE_KEY_ALIAS") as String?
                keyPassword = project.findProperty("RELEASE_KEY_PASSWORD") as String?
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    // Three editions built from one source tree — see MEMORY/desain-arsitektur-teknikal.md.
    // - full: everything, personal use. AccessibilityService live-scan + Sheets sync.
    // - accessibilityOnly: live-scan kept, Sheets sync dropped.
    // - commercial: the one meant for the Play Store listing — neither
    //   AccessibilityService nor Sheets sync is even compiled in, so the APK's
    //   manifest never declares BIND_ACCESSIBILITY_SERVICE at all. Hiding the
    //   button alone would NOT be enough for Play policy purposes — review looks
    //   at what the manifest declares, not what the UI exposes.
    flavorDimensions += "edition"
    productFlavors {
        create("full") {
            dimension = "edition"
            applicationIdSuffix = ".full"
            versionNameSuffix = "-full"
            buildConfigField("boolean", "FEATURE_ACCESSIBILITY_ENABLED", "true")
            buildConfigField("boolean", "FEATURE_SHEETS_SYNC_ENABLED", "true")
        }
        create("accessibilityOnly") {
            dimension = "edition"
            applicationIdSuffix = ".a11y"
            versionNameSuffix = "-a11y"
            buildConfigField("boolean", "FEATURE_ACCESSIBILITY_ENABLED", "true")
            buildConfigField("boolean", "FEATURE_SHEETS_SYNC_ENABLED", "false")
        }
        create("commercial") {
            dimension = "edition"
            buildConfigField("boolean", "FEATURE_ACCESSIBILITY_ENABLED", "false")
            buildConfigField("boolean", "FEATURE_SHEETS_SYNC_ENABLED", "false")
        }
    }

    // "full" and "accessibilityOnly" both need the real AccessibilityService
    // code — kept as ONE copy under src/sharedAccessibility instead of
    // duplicated per flavor, so there's still a single source of truth to fix
    // bugs in. "commercial" does not include this dir, so the class/resource
    // simply doesn't exist in that variant's compile — not just hidden at runtime.
    sourceSets {
        getByName("full") {
            java.srcDir("src/sharedAccessibility/java")
            res.srcDir("src/sharedAccessibility/res")
        }
        getByName("accessibilityOnly") {
            java.srcDir("src/sharedAccessibility/java")
            res.srcDir("src/sharedAccessibility/res")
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
    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:numberengine"))
    implementation(project(":core:data"))
    implementation(project(":core:export"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.mlkit.text.recognition)
    implementation(libs.zxing.core)

    implementation(libs.kotlinx.coroutines.android)
    // Used by OCR (ML Kit's Task.await()) — needed in every flavor, not just Sheets.
    implementation(libs.kotlinx.coroutines.play.services)

    // Sheets sync (AuthorizationClient/Identity) is a "full"-only feature —
    // keep the OAuth library out of accessibilityOnly/commercial APKs entirely.
    "fullImplementation"(libs.play.services.auth)

    testImplementation(libs.junit)
    testImplementation("org.json:json:20231013")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
