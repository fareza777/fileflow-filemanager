package com.fileflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fileflow.app.data.prefs.ThemeMode
import com.fileflow.app.ui.AppRoot
import com.fileflow.app.ui.RootViewModel
import com.fileflow.app.ui.components.AdsConsent
import com.fileflow.app.ui.components.messageRes
import com.fileflow.app.core.billing.BillingManager
import com.fileflow.app.core.ads.AdMoments
import com.fileflow.app.core.ads.InterstitialAdManager
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.fileflow.app.ui.theme.FileFlowTheme
import com.fileflow.app.ui.theme.TypefaceProvider
import com.fileflow.app.ui.util.LocalUserSettings
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val rootViewModel: RootViewModel by viewModels()

    @Inject lateinit var typefaces: TypefaceProvider
    @Inject lateinit var billing: BillingManager
    @Inject lateinit var adMoments: AdMoments
    @Inject lateinit var interstitialAds: InterstitialAdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Starts the typeface read on a background thread before the first
        // frame, instead of stalling composition while it opens a font file.
        typefaces.warmUp()

        // Consent is gathered once, on the first launch, and never blocks the
        // UI: the app is fully usable with ads switched off. Someone who has
        // removed ads gets neither the consent form nor the ad SDK, so this
        // waits for the stored purchase answer (a local read, not the network).
        lifecycleScope.launch {
            val removed = billing.adsRemoved.filterNotNull().first()
            if (!removed) AdsConsent.ensureConsent(this@MainActivity) { }
        }

        // Interstitials are only ever offered here, while this activity is in
        // the foreground, and only after a user-initiated operation succeeded.
        // The manager applies the frequency rules and the ad gate.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                adMoments.moments.collect { interstitialAds.onOperationSucceeded(this@MainActivity) }
            }
        }

        // Purchase outcomes are shown once, here, not by every screen.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                billing.events.collect { event ->
                    Toast.makeText(this@MainActivity, event.messageRes(), Toast.LENGTH_LONG).show()
                }
            }
        }

        setContent {
            val settings by rootViewModel.settings.collectAsStateWithLifecycle()
            val fontFamily by typefaces.family
            val monoFamily by typefaces.monoFamily
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                // The status bar sits on the canvas; the navigation bar sits on
                // the dark dock in both themes, so its system buttons stay light.
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = false
            }
            FileFlowTheme(
                themeMode = settings.themeMode,
                colorTheme = settings.colorTheme,
                fontFamily = fontFamily,
                monoFamily = monoFamily,
            ) {
                CompositionLocalProvider(
                    LocalUserSettings provides settings,
                ) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        AppRoot(openTransferOnStart = openTransferOnStart)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Startup and every return to the app: the purchase may have been made,
        // refunded or restored on another device in the meantime.
        billing.refresh()
    }

    /**
     * Read from the launch intent once. The notification's whole job is to bring
     * the user back to a screen they deliberately left running, so landing on
     * Home and asking them to find it again would miss the point.
     */
    private val openTransferOnStart: Boolean
        get() = intent?.getBooleanExtra(EXTRA_OPEN_TRANSFER, false) == true

    companion object {
        const val EXTRA_OPEN_TRANSFER = "open_transfer"
    }
}
