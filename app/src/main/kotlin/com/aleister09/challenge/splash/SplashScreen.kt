package com.aleister09.challenge.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.aleister09.challenge.R
import com.aleister09.challenge.core.designsystem.theme.ChallengeTheme

/** Android draws the icon of its own splash at this size. Using the same one keeps the logo still between both. */
private val SystemSplashIconSize = 288.dp

/** Shows the logo while the session is read, and then calls one of the two functions, once. */
@Composable
fun SplashScreen(
    onSignedOut: () -> Unit,
    onSignedIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val currentOnSignedOut by rememberUpdatedState(onSignedOut)
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)

    LaunchedEffect(viewModel) {
        viewModel.onIntent(SplashIntent.CheckSession)
        viewModel.effects.collect { effect ->
            when (effect) {
                SplashEffect.NavigateToLogin -> currentOnSignedOut()
                SplashEffect.NavigateToTransactions -> currentOnSignedIn()
            }
        }
    }

    SplashContent(modifier = modifier)
}

@Composable
private fun SplashContent(modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.ic_splash_logo),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier.size(SystemSplashIconSize),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SplashContentPreview() {
    ChallengeTheme {
        SplashContent()
    }
}
