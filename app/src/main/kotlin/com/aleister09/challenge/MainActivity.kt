package com.aleister09.challenge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme
import com.aleister09.challenge.splash.SplashScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChallengeTheme {
                // The navigation flow will give both destinations. Until then, the app stays here.
                SplashScreen(onSignedOut = {}, onSignedIn = {})
            }
        }
    }
}
