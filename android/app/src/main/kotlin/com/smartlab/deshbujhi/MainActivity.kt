package com.smartlab.deshbujhi

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.data.UsageTracker
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.GameSounds
import com.smartlab.deshbujhi.core.designsystem.LocalGameSounds
import com.smartlab.deshbujhi.core.designsystem.LocalHapticsEnabled
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.FeelSettings
import com.smartlab.deshbujhi.core.model.ThemeChoice
import com.smartlab.deshbujhi.feature.settings.AppGate
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The player's choices that shape the whole app: theme, sounds and the tick of buttons. */
@HiltViewModel
class AppViewModel @Inject constructor(settings: AppSettingsRepository) : ViewModel() {
    val feel: StateFlow<FeelSettings> = settings.feel.stateIn(viewModelScope, SharingStarted.Eagerly, FeelSettings())
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    @Inject lateinit var usage: UsageTracker

    /** The shared link or push the app was opened with, until its screen is shown. */
    private var pendingLink by mutableStateOf<AppLink?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A restored activity still carries its first intent; its link was followed already.
        if (savedInstanceState == null) {
            pendingLink = linkOf(intent)
            usage.track("app_open")
        }
        setContent {
            val feel by appViewModel.feel.collectAsStateWithLifecycle()
            val sounds = remember { GameSounds() }
            SideEffect { sounds.enabled = feel.sound }

            val dark = when (feel.theme) {
                ThemeChoice.SYSTEM -> isSystemInDarkTheme()
                ThemeChoice.LIGHT -> false
                ThemeChoice.DARK -> true
            }
            DeshTheme(darkTheme = dark) {
                CompositionLocalProvider(
                    LocalHapticsEnabled provides feel.haptics,
                    LocalGameSounds provides sounds,
                ) {
                    AppGate {
                        DeshBujhiNavigation(
                            link = pendingLink,
                            onLinkOpened = { pendingLink = null },
                            track = usage::track,
                            onChangeLanguage = { language ->
                                usage.track("language_changed", mapOf("language" to language))
                                AppLanguage.set(this, language)
                                // Every screen is drawn again with the texts of the new language.
                                recreate()
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // The app left the screen: what was noted goes to the server now.
        usage.flush()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        linkOf(intent)?.let { pendingLink = it }
    }

    private fun linkOf(intent: Intent?): AppLink? = when {
        intent == null -> null
        intent.action == Intent.ACTION_VIEW -> intent.dataString?.let(AppLink::parse)
        // A tapped push carries the name of its screen.
        else -> AppLink.ofPush(intent.getStringExtra(AppLink.PUSH_OPENS))
    }
}
