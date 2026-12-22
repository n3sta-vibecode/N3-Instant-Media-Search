/*
 * Copyright 2025 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  // Note: set apply to true to enable google-services (requires google-services.json).
  alias(libs.plugins.google.services) apply false
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.protobuf)
  alias(libs.plugins.hilt.application)
  alias(libs.plugins.oss.licenses)
  alias(libs.plugins.ksp)
}

android {
  namespace = "com.google.ai.edge.gallery"
  compileSdk { this.version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
      applicationId = "com.n3.instant.media.search"
      minSdk = 31
      targetSdk = 37
      versionCode = 73
      versionName = "1.0.26-n3.12"

    // Needed for HuggingFace auth workflows.
    // Use the scheme of the "Redirect URLs" in HuggingFace app.
    manifestPlaceholders["appAuthRedirectScheme"] =
        "REPLACE_WITH_YOUR_REDIRECT_SCHEME_IN_HUGGINGFACE_APP"
    manifestPlaceholders["applicationName"] = "com.google.ai.edge.gallery.GalleryApplication"
    manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher_search"

    buildConfigField("String", "FEEDBACK_API_KEY", "\"\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    // N3: arm64 only (S25 Ultra), keeps the APK much smaller.
    ndk { abiFilters += listOf("arm64-v8a") }
  }

  signingConfigs {
    // Keep using the repository-local key when it is present, but do not require it in source
    // archives. Android Gradle Plugin's standard per-user debug key is used otherwise.
    // Store builds must never reuse this key.
    getByName("debug") {
      val workspaceDebugKeystore = file("../../../debug.keystore")
      if (workspaceDebugKeystore.isFile) {
        storeFile = workspaceDebugKeystore
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Preserve the established local release key for this project's direct APK workflow.
      signingConfig = signingConfigs.getByName("debug")
    }

    // Dedicated unsigned artifact target for F-Droid's source-build pipeline.
    // This is only build-type scaffolding: dependency and binary audits listed in
    // F-DROID-READINESS.md still have to pass before this is submitted to F-Droid.
    create("fdroid") {
      initWith(getByName("release"))
      isDebuggable = false
      isMinifyEnabled = false
      matchingFallbacks += listOf("release")
      // F-Droid must sign the accepted build with its own repository key.
      signingConfig = null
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
  packaging {
    jniLibs {
      pickFirsts.add("**/liblitertlm_jni.so")
      // Never package proprietary Qualcomm QNN runtime binaries from the source tree.
      excludes.add("**/libQnn*.so")
      // NPU dispatch libs (Apache-2.0) must be extracted to nativeLibraryDir for LiteRT.
      useLegacyPackaging = true
    }
  }
}

// AGP does not supply the dependency report for debug variants, so the OSS Licenses plugin
// normally generates only a "Debug License Info" placeholder there. Use the complete license
// resources generated for release in the debug app as well, and suppress that placeholder task.
android.sourceSets.getByName("debug").res.srcDir(
  file("$buildDir/generated/res/releaseOssLicensesTask")
)
tasks.matching { it.name == "debugOssLicensesTask" }.configureEach { enabled = false }
// AGP has several debug tasks that inspect source-set resources before merging them
// (navigation resources, source-set mapping, deep-link extraction, and resource generation).
// All debug tasks must wait for the release task that produces the complete license resources.
tasks.configureEach {
  if (name.contains("Debug")) {
    dependsOn("releaseOssLicensesTask")
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_11)
    freeCompilerArgs.addAll("-Xskip-metadata-version-check")
  }
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.ui.tooling.preview)
  implementation(libs.androidx.material3)
  implementation(libs.androidx.compose.navigation)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlin.reflect)
  implementation(libs.material.icon.extended)
  implementation(libs.androidx.work.runtime)
  implementation(libs.androidx.datastore)
  implementation(libs.com.google.code.gson)
  implementation(libs.androidx.lifecycle.process)
  implementation(libs.androidx.security.crypto)
  implementation(libs.androidx.webkit)
  implementation(libs.litertlm)
  implementation(libs.commonmark)
  implementation(libs.richtext)
  implementation(libs.camerax.core)
  implementation(libs.camerax.camera2)
  implementation(libs.camerax.lifecycle)
  implementation(libs.camerax.view)
  implementation(libs.openid.appauth)
  implementation(libs.androidx.splashscreen)
  implementation(libs.protobuf.javalite)
  implementation(libs.protobuf.kotlin.lite)
  implementation(libs.hilt.android)
  implementation(libs.hilt.navigation.compose)
  implementation(libs.play.services.oss.licenses)
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.analytics)
  implementation(libs.firebase.messaging)
  implementation(libs.androidx.exifinterface)
  implementation(libs.moshi.kotlin)
  ksp(libs.hilt.android.compiler)
  ksp("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.0")
  annotationProcessor("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.0")
  testImplementation(libs.junit)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(libs.hilt.android.testing)
  debugImplementation(libs.androidx.ui.tooling)
  debugImplementation(libs.androidx.ui.test.manifest)
  ksp(libs.moshi.kotlin.codegen)
  implementation(libs.mlkit.genai.prompt)
  implementation(libs.tasks.retrieval)
  implementation(libs.mlkit.genai.common)
  // N3.7: Android AppFunctions (searchPhotos etc.) for other assistants.
}

configurations.all { resolutionStrategy.force("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.0") }

protobuf {
  protoc { artifact = "com.google.protobuf:protoc:4.26.1" }
  generateProtoTasks {
    all().forEach { task ->
      task.builtins {
        create("java") { option("lite") }
        create("kotlin") { option("lite") }
      }
    }
  }
}
