package com.smartsave.contacts

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.smartsave.contacts.data.prefs.UserPreferences
import com.smartsave.contacts.domain.settings.ThemeMode
import com.smartsave.contacts.navigation.AppNavHost
import com.smartsave.contacts.navigation.Screen
import com.smartsave.contacts.share.EXTRA_OPEN_REVIEW
import com.smartsave.contacts.ui.theme.SmartSaveTheme
import com.smartsave.contacts.util.AppLocale
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var userPreferences: UserPreferences

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openReview = intent?.getBooleanExtra(EXTRA_OPEN_REVIEW, false) ?: false
        setContent {
            val onboardingDone by userPreferences.onboardingDone.collectAsState(initial = null)
            val themeMode by userPreferences.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val darkTheme =
                when (themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            SmartSaveTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Wait for the saved flag so the wrong first screen never flashes.
                        onboardingDone?.let { done ->
                            AppNavHost(
                                startDestination =
                                    when {
                                        openReview -> Screen.Review.route
                                        !done -> Screen.Onboarding.route
                                        else -> Screen.Home.route
                                    },
                                onOnboardingFinished = { lifecycleScope.launch { userPreferences.setOnboardingDone(true) } },
                            )
                        }
                    }
                }
            }
        }
    }
}
