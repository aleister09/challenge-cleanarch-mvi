package com.aleister09.challenge

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.navigation.AppNavigation
import com.aleister09.challenge.session.UserActivityViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val userActivity: UserActivityViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Blocks screenshots and recordings, and hides the app in the list of recent apps.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            ChallengeTheme {
                AppNavigation()
            }
        }
    }

    /** Coming back to the app is activity too. If the session expired in the meantime, this closes it. */
    override fun onStart() {
        super.onStart()
        userActivity.onUserActivity()
    }

    /** Android calls it for every touch and key, on any screen. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        userActivity.onUserActivity()
    }
}
