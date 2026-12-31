plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.capixabaapps.dsxtrose"
    compileSdk = 36
    ndkVersion = "26.3.11579264"

    defaultConfig {
        applicationId = "com.capixabaapps.dsxtrose"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.environmentVariable("DSXTROSE_CODE").orNull?.toInt() ?: 2
        versionName = providers.environmentVariable("DSXTROSE_VERSION").orNull ?: "0.1.1"
        externalNativeBuild {
            cmake {
                val opt = providers.gradleProperty("dsxtrose.opt").orElse("3").get()
                val thin = providers.gradleProperty("dsxtrose.thinLto").orElse("ON").get()
                val profile = providers.gradleProperty("dsxtrose.profile").orNull
                arguments += listOf("-DDSXTROSE_OPT=$opt", "-DDSXTROSE_THINLTO=$thin",
                    "-DDSXTROSE_PROFILE=" + (profile?.let { rootProject.file(it).absolutePath } ?: ""))
            }
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // O core nativo (DSperate) é compilado só para arm64-v8a.
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    val uploadFile = rootProject.file("keystores/dsxtrose/upload.p12")
    val passwordFile = rootProject.file("keystores/dsxtrose/password")
    val uploadPassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
        ?: passwordFile.takeIf { it.isFile }?.readText()?.trimEnd()
    val canSign = uploadFile.isFile && !uploadPassword.isNullOrBlank()
    if (canSign) {
        signingConfigs.create("upload") {
            storeFile = uploadFile
            storeType = "PKCS12"
            storePassword = uploadPassword
            keyAlias = "dsxtrose-upload"
            keyPassword = uploadPassword
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (canSign) signingConfig = signingConfigs.getByName("upload")
        }
        debug {
            // Assinatura debug padrão do Android (nenhuma keystore custom).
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
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.runner)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
