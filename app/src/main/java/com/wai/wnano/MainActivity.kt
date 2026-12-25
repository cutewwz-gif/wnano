package com.wai.wnano

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.compose.material3.AppScaffold
import com.wai.wnano.ui.navigation.AppNavigation
import com.wai.wnano.ui.theme.WnanoTheme
import com.watch.osmo.ui.Prefs

class MainActivity : ComponentActivity() {
    private val session: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        session.attach(this)
        val missing = session.requiredPermissions()
        if (missing.isNotEmpty()) {
            requestPermissions(missing, 1001)
        }
        setContent {
            WnanoTheme(hapticsEnabled = Prefs.vibrate()) {
                AppScaffold {
                    AppNavigation(session)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyKeepScreenOn(session.ui.value.keepScreenOn || session.ui.value.transferring)
    }

    fun applyKeepScreenOn(keep: Boolean) {
        if (keep) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
