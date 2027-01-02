import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.SequenceInputStream
import java.util.Collections
import java.util.zip.GZIPInputStream

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

android {
  namespace = "com.abirxdhack.lexora"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.abirxdhack.lexora"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    ndk {
      abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
    }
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
      isMinifyEnabled = true
      isShrinkResources = true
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
  androidResources {
    noCompress += listOf("xz")
  }
  splits {
    abi {
      isEnable = false
    }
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

    fun hasGzipMagic(file: File): Boolean {
      if (!file.isFile || file.length() < 2L) return false
      val magic = ByteArray(2)
      FileInputStream(file).use { it.read(magic) }
      return magic[0] == 0x1f.toByte() && magic[1] == 0x8b.toByte()
    }

    fun extractStreamToDict(stream: java.io.InputStream, dictDst: File, stampMs: Long) {
      val tmp = outDir.resolve("dictionary.db.tmp")
      GZIPInputStream(stream.buffered(64 * 1024)).use { input ->
        FileOutputStream(tmp).buffered(64 * 1024).use { output ->
          input.copyTo(output, bufferSize = 64 * 1024)
        }
      }
      if (dictDst.exists()) dictDst.delete()
      if (!tmp.renameTo(dictDst)) {
        tmp.copyTo(dictDst, overwrite = true)
        tmp.delete()
      }
      dictDst.setLastModified(stampMs)
    }

    val srcDirFile = sourceDir.asFile
    val gzSrc = sourceDir.file("dictionary.db.gz").asFile
    val rawSrc = sourceDir.file("dictionary.db").asFile
    val gzParts = srcDirFile
      .listFiles { file -> file.isFile && file.name.startsWith("dictionary.db.gz.part") }
      ?.sortedBy { it.name }
      .orEmpty()
    val dictDst = outDir.resolve("dictionary.db")
    val dictXzDst = outDir.resolve("dictionary.db.xz")

    if (dictXzDst.isFile && dictXzDst.length() > 0L) {
      if (dictDst.exists()) dictDst.delete()
      return@doLast
    }

    when {
      gzSrc.isFile && hasGzipMagic(gzSrc) -> {
        val needsExtract = !dictDst.isFile || dictDst.length() == 0L || dictDst.lastModified() < gzSrc.lastModified()
        if (needsExtract) {
          FileInputStream(gzSrc).use { extractStreamToDict(it, dictDst, gzSrc.lastModified()) }
        }
      }
      gzParts.isNotEmpty() -> {
        val newestPartMs = gzParts.maxOf { it.lastModified() }
        val needsExtract = !dictDst.isFile || dictDst.length() == 0L || dictDst.lastModified() < newestPartMs
        if (needsExtract) {
          if (!hasGzipMagic(gzParts.first())) {
            throw GradleException(
              "data/database/${gzParts.first().name} is not a valid gzip archive segment."
            )
          }
          val streams = gzParts.map { FileInputStream(it).buffered(64 * 1024) }
          try {
            SequenceInputStream(Collections.enumeration(streams)).use { combined ->
              extractStreamToDict(combined, dictDst, newestPartMs)
            }
          } finally {
            streams.forEach { runCatching { it.close() } }
          }
        }
      }
      rawSrc.isFile && rawSrc.length() > 300_000_000L -> {
        val needsCopy = !dictDst.isFile || dictDst.length() != rawSrc.length() || dictDst.lastModified() < rawSrc.lastModified()
        if (needsCopy) {
          rawSrc.copyTo(dictDst, overwrite = true)
          dictDst.setLastModified(rawSrc.lastModified())
        }
      }
      !dictDst.isFile || dictDst.length() == 0L -> {
        throw GradleException(
          "Missing canonical database: expected data/database/dictionary.db.gz, dictionary.db.gz.part*, dictionary.db, or app/src/main/assets/database/dictionary.db"
        )
      }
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
  implementation(libs.org.tukaani.xz)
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
