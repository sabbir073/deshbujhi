package com.smartlab.deshbujhi

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.AppLanguage
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.data.NoticeRepository
import com.smartlab.deshbujhi.core.data.PictureRepository
import com.smartlab.deshbujhi.core.data.ShareRepository
import com.smartlab.deshbujhi.core.data.SkyRepository
import com.smartlab.deshbujhi.core.data.UsageTracker
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.GameSounds
import com.smartlab.deshbujhi.core.designsystem.LocalGameSounds
import com.smartlab.deshbujhi.core.designsystem.LocalHapticsEnabled
import com.smartlab.deshbujhi.core.designsystem.component.LocalPictures
import com.smartlab.deshbujhi.core.designsystem.component.PictureSource
import com.smartlab.deshbujhi.core.designsystem.scene.LocalLiveSky
import com.smartlab.deshbujhi.core.designsystem.share.LocalShareLinks
import com.smartlab.deshbujhi.core.designsystem.share.ShareLinks
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.FeelSettings
import com.smartlab.deshbujhi.core.model.ThemeChoice
import com.smartlab.deshbujhi.core.notifications.PhoneShade
import com.smartlab.deshbujhi.core.notifications.RoundTimer
import com.smartlab.deshbujhi.feature.settings.AppGate
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The player's choices that shape the whole app: theme, sounds and the tick of buttons. */
@HiltViewModel
class AppViewModel @Inject constructor(settings: AppSettingsRepository) : ViewModel() {
    val feel: StateFlow<FeelSettings> = settings.feel.stateIn(viewModelScope, SharingStarted.Eagerly, FeelSettings())
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    @Inject lateinit var usage: UsageTracker

    @Inject lateinit var pictures: PictureRepository

    @Inject lateinit var shares: ShareRepository

    @Inject lateinit var skies: SkyRepository

    @Inject lateinit var roundTimer: RoundTimer

    @Inject lateinit var shade: PhoneShade

    @Inject lateinit var notices: NoticeRepository

    private val shareLinks by lazy {
        object : ShareLinks {
            override suspend fun linkTo(what: Shareable, english: Boolean): String? = when (what) {
                is Shareable.Invitation -> what.link
                is Shareable.Made -> shares.link(what.kind.name.lowercase(), what.ref, english)
            }

            override suspend fun cardOf(link: String): Bitmap? = shares.card(link)

            override val home = ShareRepository.HOME
        }
    }

    private val pictureSource by lazy {
        object : PictureSource {
            override fun inMemory(path: String): Bitmap? = pictures.inMemory(path)

            override suspend fun load(path: String): Bitmap? = pictures.load(path)
        }
    }

    /** Android's own question whether the app may show notifications. The answer needs no handling. */
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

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
        // The player asked somebody something: the answer arrives as a notification.
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                notices.awaiting.collect { askForNotificationsOnce(KEY_ASKED_FOR_ANSWERS) }
            }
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
            val sky by skies.sky.collectAsStateWithLifecycle()
            DeshTheme(darkTheme = dark) {
                CompositionLocalProvider(
                    LocalHapticsEnabled provides feel.haptics,
                    LocalGameSounds provides sounds,
                    LocalPictures provides pictureSource,
                    LocalShareLinks provides shareLinks,
                    LocalLiveSky provides sky,
                ) {
                    AppFrame {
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
                                onHomeAfterRound = { askForNotificationsOnce(KEY_NOTIFICATIONS_ASKED) },
                                onPlace = shade::placeShown,
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Duel invites and news arrive as notifications, which newer Android versions show only
     * with the player's leave. Asked once back home after a round, when the player knows what the
     * app is about, and once more after a first request or duel. Never again by the app after that.
     */
    private fun askForNotificationsOnce(occasion: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        if (prefs.getBoolean(occasion, false)) return
        prefs.edit().putBoolean(occasion, true).apply()
        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onStart() {
        super.onStart()
        roundTimer.appShown()
        shade.appShown()
    }

    override fun onStop() {
        super.onStop()
        shade.appHidden()
        // Turning the phone or changing the language is no leaving.
        if (!isChangingConfigurations) roundTimer.appHidden()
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
        else -> when (val link = AppLink.ofPush(intent.getStringExtra(AppLink.PUSH_OPENS))) {
            is AppLink.Duel -> link.copy(accept = intent.getBooleanExtra(AppLink.PUSH_ACCEPT, false))
            else -> link
        }
    }

    private companion object {
        const val PREFS = "app"
        const val KEY_NOTIFICATIONS_ASKED = "notifications_asked"
        const val KEY_ASKED_FOR_ANSWERS = "notifications_asked_answers"
    }
}
