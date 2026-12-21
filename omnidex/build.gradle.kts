plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

repositories {
    google()
    mavenCentral()
}

android {
    namespace = "com.omnidex.app"
    compileSdk = 34
    buildToolsVersion = "34.0.0"
    defaultConfig {
        applicationId = "com.omnidex.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 25
        versionName = "1.24.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.systemProperty("robolectric.graphicsMode", "NATIVE")
                // Resolve Robolectric's Android runtime through Gradle instead of letting
                // the test JVM download it from Maven on first run, which fails CI on a
                // flaky connection.
                test.dependsOn("stageRobolectricRuntime")
                test.systemProperty("robolectric.offline", "true")
                test.systemProperty("robolectric.logging", "stdout")
                test.testLogging { showStandardStreams = true }
                test.systemProperty(
                    "robolectric.dependency.dir",
                    layout.buildDirectory.dir("robolectric-deps").get().asFile.absolutePath
                )
                // Robolectric's Android runtime depends on Conscrypt native
                // libraries that are not published for ARM hosts. GitHub
                // Actions is x86_64, so the launch test still runs in CI.
                if (System.getProperty("os.arch") !in setOf("x86_64", "amd64")) {
                    test.exclude("**/MainActivityLaunchTest*")
                }
            }
        }
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    kotlin {
        jvmToolchain(17)
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

/**
 * Strong skipping memoises lambdas and lets composables with unstable
 * parameters (VaultEntry holds Lists/Maps, so it is unstable) skip when the
 * same instance comes back. Without it every LazyColumn row re-runs on each
 * parent recomposition, e.g. on every keystroke in the vault search field.
 * It is the default in Compose 2.0; this enables it for the 1.5.x compiler.
 */
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    kotlinOptions {
        freeCompilerArgs = freeCompilerArgs + listOf(
            "-P",
            "plugin:androidx.compose.compiler.plugins.kotlin:strongSkipping=true"
        )
    }
}

val robolectricSdk33 by configurations.creating
val robolectricSdk34 by configurations.creating

val stageRobolectricRuntime by tasks.registering(Copy::class) {
    // Two configurations: Gradle would otherwise treat the two versions of the same module
    // as one dependency and stage only the newest jar.
    from(robolectricSdk33)
    from(robolectricSdk34)
    into(layout.buildDirectory.dir("robolectric-deps"))
}

dependencies {
    // Core
    implementation(libs.android.core.ktx)
    implementation(libs.android.material)

    // Compose
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.coil.compose)
    implementation(libs.android.fragment)
    implementation(libs.compose.navigation)
    implementation(libs.compose.activity)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Lifecycle
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.ktx)

    // Biometric
    implementation(libs.biometric)

    // EncryptedSharedPreferences / MasterKeys
    implementation(libs.security.crypto)

    // Serialization
    implementation(libs.kotlinx.serialization)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.robolectric)
    add("robolectricSdk33", "org.robolectric:android-all-instrumented:13-robolectric-9030017-i6")
    add("robolectricSdk34", "org.robolectric:android-all-instrumented:14-robolectric-10818077-i6")
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
}
