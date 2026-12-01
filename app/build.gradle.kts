import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val mapsApiKey: String = (
    localProperties.getProperty("MAPS_API_KEY")
        ?: System.getenv("MAPS_API_KEY")
        ?: ""
).trim()

// Параметри підпису лежать поза git (keystore.properties і release.jks).
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

android {
    namespace = "ua.kpi.iot_lighting.prac6"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "ua.kpi.iot_lighting.prac6"
        minSdk = 30
        targetSdk = 37
        versionCode = 6
        versionName = "6.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("Boolean", "HAS_MAPS_KEY", mapsApiKey.isNotEmpty().toString())
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey.ifEmpty { "NO_MAPS_API_KEY" }
    }

    signingConfigs {
        if (keystoreProperties.getProperty("storeFile") != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8 стискає код і прибирає невикористані ресурси (ПЗ27).
            optimization {
                enable = true
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
            isShrinkResources = true
        }
    }

    // Дві збірки: демонстраційна та повна (ПЗ27, середній рівень).
    flavorDimensions += "edition"
    productFlavors {
        create("demo") {
            dimension = "edition"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            buildConfigField("Boolean", "DEMO_EDITION", "true")
        }
        create("full") {
            dimension = "edition"
            buildConfigField("Boolean", "DEMO_EDITION", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Схеми Room зберігаються для контролю міграцій
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Локальне сховище (кеш) — Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // Мережеві джерела даних — Retrofit + Gson
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    // Реактивні потоки та ViewModel (ПЗ13)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    // Інтерактивна карта та геолокація (ПЗ14, ПЗ16)
    implementation(libs.maps.compose)
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)
    // Графіки з прикладу методички (ПЗ19): MPAndroidChart
    implementation(libs.mpandroidchart)
    // Планування локальних сповіщень (ПЗ18)
    implementation(libs.androidx.work.runtime)
    // Навігація між екранами (ПЗ26, потрібна і для РГР)
    implementation(libs.androidx.navigation.compose)
    // Завантаження фотографій вкладень з кешем (ПЗ23)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

jacoco {
    toolVersion = "0.8.13"
}

// Покриття юніт-тестів (ПЗ25). Звіт лежить у build/reports/jacoco.
tasks.withType<Test>().configureEach {
    extensions.configure<org.gradle.testing.jacoco.plugins.JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.register<org.gradle.testing.jacoco.tasks.JacocoReport>("jacocoTestReport") {
    dependsOn("testFullDebugUnitTest")
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    val classes = files(
        layout.buildDirectory.dir("tmp/kotlin-classes/fullDebug"),
        layout.buildDirectory.dir("intermediates/built_in_kotlinc/fullDebug/compileFullDebugKotlin/classes"),
    )
    classDirectories.setFrom(
        classes.asFileTree.matching {
            exclude(
                "**/R.class",
                "**/R$*.class",
                "**/BuildConfig.*",
                "**/Manifest*.*",
                "**/*_Factory*.*",
                "**/*_Hilt*.*",
                "**/ui/theme/**",
            )
        },
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(
        fileTree(layout.buildDirectory.dir("jacoco")) { include("*.exec") },
    )
}
