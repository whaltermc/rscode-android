import java.io.File
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.rokartur.rscode.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.rokartur.rscode.mobile"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "1280m"
                // One JVM per test class: Robolectric loads app classes in its own classloader,
                // and the native library can only be loaded by one classloader per JVM.
                it.forkEvery = 1
                it.systemProperty("roborazzi.test.record", "true")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Rust core (rust/rscode-core)
// ---------------------------------------------------------------------------
// The native library is built from source and is not committed:
//   * JVM unit tests load a host build (target/release/librscode_core.so).
//   * Android builds cross-compile with cargo-ndk into src/main/jniLibs/<abi>/.
val rustCrateDir = rootProject.layout.projectDirectory.dir("rust/rscode-core")
val localCargoHome = rootProject.file(".toolchain/cargo")
val localRustupHome = rootProject.file(".toolchain/rustup")
val hostRustLibrary = rustCrateDir.file("target/release/librscode_core.so").asFile
val androidNativeDir = file("src/main/jniLibs")

fun org.gradle.api.tasks.Exec.configureRustEnv() {
    if (localRustupHome.isDirectory) {
        environment("RUSTUP_HOME", localRustupHome.absolutePath)
    }
    if (localCargoHome.isDirectory) {
        environment("CARGO_HOME", localCargoHome.absolutePath)
        environment(
            "PATH",
            File(localCargoHome, "bin").absolutePath + File.pathSeparator + System.getenv("PATH").orEmpty()
        )
    }
}

val buildRustHost by tasks.registering(Exec::class) {
    group = "rust"
    description = "Builds the Rust core for the host JVM tests."
    workingDir = rustCrateDir.asFile
    commandLine("cargo", "build", "--release")
    configureRustEnv()
    inputs.file(rustCrateDir.file("Cargo.toml").asFile)
    inputs.dir(rustCrateDir.dir("src").asFile)
    outputs.file(hostRustLibrary)
}

tasks.withType<Test>().configureEach {
    dependsOn(buildRustHost)
    val rustLibDir = hostRustLibrary.parentFile.absolutePath
    // Set the library path at execution time so later Android plugin defaults cannot replace it.
    doFirst {
        val separator = File.pathSeparator
        val current = systemProperties["java.library.path"]?.toString()
            ?: System.getProperty("java.library.path").orEmpty()
        val entries = current.split(separator).filter { it.isNotBlank() }
        if (rustLibDir !in entries) {
            systemProperty("java.library.path", (listOf(rustLibDir) + entries).joinToString(separator))
        }
    }
}

val buildRustAndroid by tasks.registering(Exec::class) {
    group = "rust"
    description = "Cross-compiles the Rust core for Android ABIs with cargo-ndk."
    workingDir = rustCrateDir.asFile
    commandLine(
        "cargo", "ndk",
        "-t", "arm64-v8a",
        "-t", "armeabi-v7a",
        "-t", "x86_64",
        "-t", "x86",
        "-o", androidNativeDir.absolutePath,
        "build", "--release"
    )
    configureRustEnv()
    inputs.file(rustCrateDir.file("Cargo.toml").asFile)
    inputs.dir(rustCrateDir.dir("src").asFile)
    outputs.dir(androidNativeDir)
}

tasks.named("preBuild") {
    dependsOn(buildRustAndroid)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.documentfile)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
