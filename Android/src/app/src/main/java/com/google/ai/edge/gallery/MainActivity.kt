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

package com.google.ai.edge.gallery

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.ai.edge.gallery.common.PermissionsResultListener
import com.google.ai.edge.gallery.common.VirtualDevicePermissionsHost
import com.google.ai.edge.gallery.ui.common.MobileDataDownloadConfirmationHost
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.google.ai.edge.gallery.ui.theme.GalleryTheme
import com.google.ai.edge.gallery.ui.theme.SystemBars
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.ExperimentalFlags
import com.google.firebase.analytics.FirebaseAnalytics
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.CopyOnWriteArraySet

@AndroidEntryPoint
class MainActivity : ComponentActivity(), VirtualDevicePermissionsHost {

  private val modelManagerViewModel: ModelManagerViewModel by viewModels()
  private val permissionsResultListeners = CopyOnWriteArraySet<PermissionsResultListener>()
  private var contentSet: Boolean = false

  override fun registerPermissionsResultListener(listener: PermissionsResultListener) {
    permissionsResultListeners.add(listener)
  }

  override fun unregisterPermissionsResultListener(listener: PermissionsResultListener) {
    permissionsResultListeners.remove(listener)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    // Install before super.onCreate so Android can apply the transparent splash theme from the
    // first frame. The app intentionally has no branded splash logo.
    installSplashScreen()
    // We intentionally pass null to discard the saved instance state bundle.
    // This prevents Jetpack Compose from automatically restoring the previous screen.
    super.onCreate(null)

    // Debug: Dump all intent extras to see what FCM unloads
    intent.extras?.let { extras ->
      for (key in extras.keySet()) {
        Log.d(TAG, "onCreate Extra -> Key: $key, Value: ${extras.get(key)}")
      }
    }

    routeLauncherIntentToSearch(intent)

    // Convert FCM Console data extras to intent data for GalleryNavGraph to pick up
    intent.getStringExtra("deeplink")?.let { link ->
      Log.d(TAG, "onCreate: Found deeplink extra: $link")
      if (link.startsWith("http://") || link.startsWith("https://")) {
        val browserIntent = Intent(Intent.ACTION_VIEW, link.toUri())
        startActivity(browserIntent)
      } else {
        intent.data = link.toUri()
      }
    }

    fun setContent() {
      if (contentSet) {
        return
      }

      setContent {
        GalleryTheme {
          Surface(modifier = Modifier.fillMaxSize()) {
            GalleryApp(modelManagerViewModel = modelManagerViewModel)
            // Asks before downloading over mobile data, whichever screen started the download.
            MobileDataDownloadConfirmationHost(modelManagerViewModel = modelManagerViewModel)
          }
        }
      }

      @OptIn(ExperimentalApi::class)
      ExperimentalFlags.enableBenchmark = false

      contentSet = true
    }

    modelManagerViewModel.loadModelAllowlist()

    // Use Android's standard splash hand-off: the theme's splash icon is transparent, so no
    // animated logo is shown, and app content appears immediately (without the old 1-second wait
    // and custom fade animation).
    setContent()

    SystemBars.configureEdgeToEdge(window)
    // Keep the screen on while the app is running for better demo experience.
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)

    routeLauncherIntentToSearch(intent)

    // Debug: Dump all intent extras to see what FCM unloads
    intent.extras?.let { extras ->
      for (key in extras.keySet()) {
        Log.d(TAG, "onNewIntent Extra -> Key: $key, Value: ${extras.get(key)}")
      }
    }

    intent.getStringExtra("deeplink")?.let { link ->
      Log.d(TAG, "onNewIntent: Found deeplink extra: $link")
      if (link.startsWith("http://") || link.startsWith("https://")) {
        val browserIntent = Intent(Intent.ACTION_VIEW, link.toUri())
        startActivity(browserIntent)
      } else {
        intent.data = link.toUri()
      }
    }
  }

  private fun routeLauncherIntentToSearch(targetIntent: Intent) {
    if (targetIntent.action == Intent.ACTION_MAIN && targetIntent.data == null) {
      targetIntent.data =
        android.net.Uri.Builder()
          .scheme("com.google.ai.edge.gallery")
          .authority("smart_album")
          .appendQueryParameter("query", " ")
          .build()
    }
  }

  override fun onRequestPermissionsResult(
    requestCode: Int,
    permissions: Array<out String>,
    grantResults: IntArray,
    deviceId: Int,
  ) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults, deviceId)
    for (listener in permissionsResultListeners) {
      listener.onPermissionsResult(requestCode, permissions, grantResults, deviceId)
    }
  }

  override fun onResume() {
    super.onResume()

    firebaseAnalytics?.logEvent(
      FirebaseAnalytics.Event.APP_OPEN,
      bundleOf(
        "app_version" to BuildConfig.VERSION_NAME,
        "app_platform" to "Android",
        "os_version" to Build.VERSION.SDK_INT.toString(),
        "device_model" to Build.MODEL,
      ),
    )
  }

  companion object {
    private const val TAG = "AGMainActivity"
  }
}
