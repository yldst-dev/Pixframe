plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val versionCodeValue = (project.findProperty("PIXFRAME_VERSION_CODE") as? String)?.toIntOrNull() ?: 1
val versionNameValue = (project.findProperty("PIXFRAME_VERSION_NAME") as? String) ?: "3.1.0"
val releaseSigningProps = listOf(
    "PIXFRAME_UPLOAD_STORE_FILE",
    "PIXFRAME_UPLOAD_STORE_PASSWORD",
    "PIXFRAME_UPLOAD_KEY_ALIAS",
    "PIXFRAME_UPLOAD_KEY_PASSWORD",
)
val hasReleaseSigning = releaseSigningProps.all { key ->
    val value = (project.findProperty(key) as? String).orEmpty()
    value.isNotBlank()
}

android {
    namespace = "com.yldst.pixframe"
    compileSdk = 37

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(project.property("PIXFRAME_UPLOAD_STORE_FILE").toString())
                storePassword = project.property("PIXFRAME_UPLOAD_STORE_PASSWORD").toString()
                keyAlias = project.property("PIXFRAME_UPLOAD_KEY_ALIAS").toString()
                keyPassword = project.property("PIXFRAME_UPLOAD_KEY_PASSWORD").toString()
            }
        }
    }

    defaultConfig {
        applicationId = "com.yldst.pixframe"
        minSdk = 29
        targetSdk = 36
        versionCode = versionCodeValue
        versionName = versionNameValue

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        localeFilters += listOf("en", "ko", "ja", "zh-rCN")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("androidx.window:window:1.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.compose.material3:material3-window-size-class:1.5.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("io.coil-kt.coil3:coil-compose:3.6.3")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
