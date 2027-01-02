import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.lexora.bxqknz"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { it.maxHeapSize = "2048m" }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}



val prepareOfflineDatabases by tasks.registering {
  val sourceDir = rootProject.layout.projectDirectory.dir("data/database")
  val destDir = layout.projectDirectory.dir("src/main/assets/database")
  inputs.dir(sourceDir)
  outputs.dir(destDir)

  doLast {
    val outDir = destDir.asFile
    outDir.mkdirs()

    listOf("lexora.db", "prepositions.db").forEach { dbName ->
      val src = sourceDir.file(dbName).asFile
      if (src.isFile) {
        val dst = outDir.resolve(dbName)
        if (!dst.isFile || dst.length() != src.length() || dst.lastModified() < src.lastModified()) {
          src.copyTo(dst, overwrite = true)
          dst.setLastModified(src.lastModified())
        }
      }
    }

    val gzSrc = sourceDir.file("dictionary.db.gz").asFile
    val dictDst = outDir.resolve("dictionary.db")
    if (gzSrc.isFile) {
      val needsExtract = !dictDst.isFile || dictDst.length() == 0L || dictDst.lastModified() < gzSrc.lastModified()
      if (needsExtract) {
        val firstBytes = ByteArray(2)
        FileInputStream(gzSrc).use { it.read(firstBytes) }
        val isGzip = (firstBytes[0] == 0x1f.toByte() && firstBytes[1] == 0x8b.toByte())
        if (!isGzip) {
          throw GradleException(
            "data/database/dictionary.db.gz is not a valid gzip archive (if using Git LFS, run 'git lfs pull' first)."
          )
        }
        val tmp = outDir.resolve("dictionary.db.tmp")
        GZIPInputStream(FileInputStream(gzSrc).buffered(64 * 1024)).use { input ->
          FileOutputStream(tmp).buffered(64 * 1024).use { output ->
            input.copyTo(output, bufferSize = 64 * 1024)
          }
        }
        if (dictDst.exists()) dictDst.delete()
        if (!tmp.renameTo(dictDst)) {
          tmp.copyTo(dictDst, overwrite = true)
          tmp.delete()
        }
        dictDst.setLastModified(gzSrc.lastModified())
      }
    } else if (!dictDst.isFile || dictDst.length() == 0L) {
      throw GradleException(
        "Missing canonical database: expected data/database/dictionary.db.gz or app/src/main/assets/database/dictionary.db"
      )
    }
  }
}

tasks.named("preBuild") {
  dependsOn(prepareOfflineDatabases)
}

// Unused dependencies are commented out to keep APK size and build time optimal.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.sqlite)
  implementation(libs.androidx.sqlite.bundled)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
