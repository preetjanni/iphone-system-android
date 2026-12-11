plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.preetjani.iphonesystem"
  compileSdk { version = release(36) { minorApiLevel = 1 } }
  // Rust core: NDK version the cargo-ndk build targets (CI installs exactly this).
  ndkVersion = "29.0.14206865"

  defaultConfig {
    applicationId = "com.preetjani.iphonesystem"
    minSdk = 26
    targetSdk = 34
    versionCode = 1
    versionName = "1.0"
    ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
  }

  // Rust core: cargo-ndk output is packaged as the app's jniLibs.
  sourceSets {
    getByName("debug") { jniLibs.srcDir("build/rustJniLibs/debug") }
    getByName("release") { jniLibs.srcDir("build/rustJniLibs/release") }
  }

  signingConfigs {
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
    }
    release {
      isMinifyEnabled = false
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures { compose = true }
  packaging {
    resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.coil.compose)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.camera.video)
  implementation(libs.kotlinx.coroutines.android)
}

// ---- Rust core (AURA pattern): build libiphone_core.so with cargo-ndk ----
// The .so is packaged from app/build/rustJniLibs/<variant>/<abi>/.
// The task skips itself (with a warning) when cargo or ANDROID_NDK_HOME is
// absent, so local Kotlin-only builds still work; RustBridge falls back to
// identical Kotlin logic when the .so is missing, so the app cannot crash.
val rustProjectDir = rootProject.file("rust")

fun registerRustJniTask(taskName: String, release: Boolean) =
    tasks.register<Exec>(taskName) {
        group = "rust"
        description = "Build libiphone_core.so (arm64-v8a + armeabi-v7a) with cargo-ndk (${if (release) "release" else "debug"})."
        workingDir = rustProjectDir
        val outDir = layout.buildDirectory.dir("rustJniLibs/${if (release) "release" else "debug"}").get().asFile
        val cargoArgs = mutableListOf(
            "cargo", "ndk", "-t", "arm64-v8a", "-t", "armeabi-v7a",
            "-o", outDir.absolutePath, "build", "-p", "iphone_core"
        )
        if (release) cargoArgs += "--release"
        commandLine(
            "sh", "-c",
            "command -v cargo >/dev/null 2>&1 || { echo 'WARNING: cargo not found - skipping Rust JNI build'; exit 0; }; " +
                "[ -n \"\$ANDROID_NDK_HOME\" ] || { echo 'WARNING: ANDROID_NDK_HOME not set - skipping Rust JNI build'; exit 0; }; " +
                "exec " + cargoArgs.joinToString(" ") { "'$it'" }
        )
    }

val buildRustJniLibsDebug = registerRustJniTask("buildRustJniLibsDebug", false)
val buildRustJniLibsRelease = registerRustJniTask("buildRustJniLibsRelease", true)

tasks.matching { it.name == "mergeDebugNativeLibs" || it.name == "mergeDebugJniLibFolders" }.configureEach { dependsOn(buildRustJniLibsDebug) }
tasks.matching { it.name == "mergeReleaseNativeLibs" || it.name == "mergeReleaseJniLibFolders" }.configureEach { dependsOn(buildRustJniLibsRelease) }
