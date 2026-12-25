package com.smartlab.deshbujhi

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.CloudCurtain
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.AnnouncementAction
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.feature.classroom.ClassCodeRoute
import com.smartlab.deshbujhi.feature.classroom.ClassDoorRoute
import com.smartlab.deshbujhi.feature.classroom.ClassMembersRoute
import com.smartlab.deshbujhi.feature.classroom.ClassesRoute
import com.smartlab.deshbujhi.feature.classroom.CreateClassRoute
import com.smartlab.deshbujhi.feature.classroom.JoinClassRoute
import com.smartlab.deshbujhi.feature.classroom.StudentClassRoute
import com.smartlab.deshbujhi.feature.classroom.TeacherClassRoute
import com.smartlab.deshbujhi.feature.home.LevelRoute
import com.smartlab.deshbujhi.feature.home.SkyPlaceRoute
import com.smartlab.deshbujhi.feature.home.StreakRoute
import com.smartlab.deshbujhi.feature.map.LightMapRoute
import com.smartlab.deshbujhi.feature.round.AfterLight
import com.smartlab.deshbujhi.feature.round.DailyRoute
import com.smartlab.deshbujhi.feature.round.DuelInviteRoute
import com.smartlab.deshbujhi.feature.round.DuelRoute
import com.smartlab.deshbujhi.feature.round.EventRoute
import com.smartlab.deshbujhi.feature.round.MistakesRoute
import com.smartlab.deshbujhi.feature.round.PracticeRoute
import com.smartlab.deshbujhi.feature.round.ResultRoute
import com.smartlab.deshbujhi.feature.round.ReviewRoute
import com.smartlab.deshbujhi.feature.round.RoundRoute
import com.smartlab.deshbujhi.feature.settings.AnnouncementRoute
import com.smartlab.deshbujhi.feature.settings.DeleteAccountRoute
import com.smartlab.deshbujhi.feature.settings.HelpRoute
import com.smartlab.deshbujhi.feature.settings.InboxRoute
import com.smartlab.deshbujhi.feature.settings.LegalRoute
import com.smartlab.deshbujhi.feature.settings.LegalText
import com.smartlab.deshbujhi.feature.settings.SettingsRoute
import com.smartlab.deshbujhi.feature.settings.SourcesRoute
import com.smartlab.deshbujhi.feature.social.AddFriendRoute
import com.smartlab.deshbujhi.feature.social.FriendsRoute
import com.smartlab.deshbujhi.feature.social.OfficeCardRoute
import com.smartlab.deshbujhi.feature.social.OfficeDirectoryRoute
import com.smartlab.deshbujhi.feature.social.PlayerRoute
import com.smartlab.deshbujhi.feature.social.ShopRoute
import com.smartlab.deshbujhi.feature.start.OnboardingRoute
import com.smartlab.deshbujhi.feature.start.ProfileSetupRoute
import com.smartlab.deshbujhi.feature.start.ReminderRoute
import com.smartlab.deshbujhi.feature.start.SignInRoute
import com.smartlab.deshbujhi.feature.start.SplashRoute
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable
private data object Splash : NavKey

@Serializable
private data object Onboarding : NavKey

@Serializable
private data object Home : NavKey

@Serializable
private data object SignIn : NavKey

@Serializable
private data object ProfileSetup : NavKey

@Serializable
private data object Reminder : NavKey

@Serializable
private data class Level(val number: Int) : NavKey

/**
 * [launchId] is new for every visit, so a round screen that Android restores
 * picks its round up again instead of starting another one.
 */
@Serializable
private data class Round(val level: Int, val round: Int, val launchId: String) : NavKey

@Serializable
private data class Result(val attemptId: String) : NavKey

@Serializable
private data class Review(val attemptId: String) : NavKey

@Serializable
private data object Mistakes : NavKey

@Serializable
private data class OfficeCard(val key: String) : NavKey

@Serializable
private data object OfficeDirectory : NavKey

@Serializable
private data object Shop : NavKey

@Serializable
private data object Streak : NavKey

@Serializable
private data object DailyChallenge : NavKey

/**
 * The map of light. After a round it shows the [added] light arrive and then goes on to
 * [thenRound] of [thenLevel]. With [choosing] it opens on the choice of a district.
 */
@Serializable
private data class MapOfLight(
    val added: Int = 0,
    val choosing: Boolean = false,
    val thenLevel: Int? = null,
    val thenRound: Int? = null,
) : NavKey

/** Where the living sky of the player is. */
@Serializable
private data object SkyPlace : NavKey

@Serializable
private data object NationalEvent : NavKey

@Serializable
private data class Player(val userId: String) : NavKey

/** [code] is the friend code of the link the app was opened with. */
@Serializable
private data class AddFriend(val code: String? = null) : NavKey

/** Choosing whom to challenge; [rivalId] is the player the screen was opened for. */
@Serializable
private data class DuelInvite(val rivalId: String?) : NavKey

/** One duel, from the invitation to the result. [accept]: the player said yes on its notification. */
@Serializable
private data class DuelMatch(val code: String, val accept: Boolean = false) : NavKey

/** The friends and the requests that wait. */
@Serializable
private data object Friends : NavKey

/** A practice of the player's mistakes; [level] 0 draws from every level. */
@Serializable
private data class Practice(val level: Int) : NavKey

@Serializable
private data object Settings : NavKey

@Serializable
private data object Help : NavKey

@Serializable
private data object Sources : NavKey

/** The privacy policy or the terms. [withTabs] is off on the way in, before there is a home to go to. */
@Serializable
private data class Legal(val text: LegalText, val withTabs: Boolean) : NavKey

@Serializable
private data object DeleteAccount : NavKey

@Serializable
private data object Inbox : NavKey

@Serializable
private data object Classes : NavKey

@Serializable
private data object CreateClass : NavKey

/** [code] is the class code of the link the app was opened with. */
@Serializable
private data class JoinClass(val code: String? = null) : NavKey

/** [created]: the class was opened a moment ago. */
@Serializable
private data class ClassCodeKey(val classId: String, val created: Boolean) : NavKey

@Serializable
private data class TeacherClass(val classId: String) : NavKey

@Serializable
private data class StudentClass(val classId: String) : NavKey

/** Everybody in a class. */
@Serializable
private data class ClassMembers(val classId: String) : NavKey

/** A class from a notification; it is not known yet whether the player teaches it or studies in it. */
@Serializable
private data class ClassDoor(val classId: String) : NavKey

@Serializable
private data class InboxMessage(val id: String) : NavKey

/**
 * [link] is the shared link the app was opened with; [onLinkOpened] tells that its screen is shown.
 * [track] notes what the player does, for our own usage figures.
 * [onChangeLanguage] shows the whole app again in the language the player picked.
 * [onHomeAfterRound] tells that the player is back home from a round.
 * [onPlace] names the duel, player, class or list on screen, so no notification tells of it too.
 */
@Composable
fun DeshBujhiNavigation(
    link: AppLink?,
    onLinkOpened: () -> Unit,
    track: (name: String, props: Map<String, String>) -> Unit,
    onChangeLanguage: (language: String) -> Unit,
    onHomeAfterRound: () -> Unit,
    onPlace: (AppLink?) -> Unit,
) {
    val backStack = rememberNavBackStack(Splash)

    // The tab of the home screen the player is on. The screens opened from it show the same bar.
    var tab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    val goToTab: (Int) -> Unit = { index ->
        backStack.backToHome()
        tab = index
    }

    // From the home and level screens clouds close over the way into a round.
    var intoRound by remember { mutableStateOf<IntoRound?>(null) }
    val goIntoRound: (Int, Int, Int) -> Unit = { level, round, minutes -> intoRound = IntoRound(newRound(level, round), minutes) }

    val screen = backStack.lastOrNull()?.screenName()
    LaunchedEffect(screen) {
        if (screen != null) track("screen_view", mapOf("screen" to screen))
    }

    // A link waits until the player is past the start screens, then opens over the home screen.
    val atHome = backStack.any { it is Home }
    var played by rememberSaveable { mutableStateOf(false) }
    val current = backStack.lastOrNull()
    LaunchedEffect(current) {
        if (current is Result) played = true
        if (current is Home && played) onHomeAfterRound()
        onPlace(current?.place())
    }
    LaunchedEffect(link, atHome) {
        if (link == null || !atHome) return@LaunchedEffect
        // The round is still open, or it ended by itself and shows its result.
        val top = backStack.last()
        if (link is AppLink.Round && (top is Result || (top as? Round)?.launchId == link.launchId)) {
            onLinkOpened()
            return@LaunchedEffect
        }
        backStack.backToHome()
        backStack.add(link.screen())
        track("link_opened", mapOf("kind" to link.kind()))
        onLinkOpened()
    }

    // What the button under a message does, wherever the message was opened.
    val followAnnouncement: (AnnouncementAction) -> Unit = { action ->
        when (action) {
            AnnouncementAction.PLAY -> goToTab(TAB_HOME)
            AnnouncementAction.EVENT -> {
                backStack.backToHome()
                backStack.add(NationalEvent)
            }
            AnnouncementAction.REMINDER -> backStack.add(Reminder)
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        modifier = Modifier.background(DeshTheme.colors.canvas),
        transitionSpec = { screenChange(forward = true) },
        popTransitionSpec = { screenChange(forward = false) },
        predictivePopTransitionSpec = { screenChange(forward = false) },
        entryProvider = entryProvider {
            entry<Splash>(metadata = mapOf(STAYS_STILL to true)) {
                SplashRoute(onDone = { onboarded -> backStack.replaceTop(if (onboarded) Home else Onboarding) })
            }
            entry<Onboarding> {
                OnboardingRoute(
                    onFinished = {
                        track("onboarding_finished", emptyMap())
                        backStack.replaceTop(Home)
                    },
                )
            }
            entry<Home> {
                MainScreen(
                    selected = tab,
                    onSelect = { tab = it },
                    onOpenDuels = { backStack.add(DuelInvite(null)) },
                    onOpenLevel = { level -> backStack.add(Level(level)) },
                    onPlayRound = goIntoRound,
                    onOpenSignIn = { backStack.add(SignIn) },
                    onOpenMistakes = { backStack.add(Mistakes) },
                    onOpenOffice = { key -> backStack.add(OfficeCard(key)) },
                    onOpenDirectory = { backStack.add(OfficeDirectory) },
                    onOpenMap = { backStack.add(MapOfLight()) },
                    onOpenSkyPlace = { if (backStack.last() !is SkyPlace) backStack.add(SkyPlace) },
                    onChangeDistrict = { backStack.add(MapOfLight(choosing = true)) },
                    onOpenShop = { backStack.add(Shop) },
                    onOpenStreak = { backStack.add(Streak) },
                    onOpenDaily = { backStack.add(DailyChallenge) },
                    onOpenEvent = { backStack.add(NationalEvent) },
                    onEditProfile = { backStack.add(ProfileSetup) },
                    onOpenPlayer = { userId -> backStack.add(Player(userId)) },
                    onAddFriend = { backStack.add(AddFriend()) },
                    onOpenFriends = { backStack.add(Friends) },
                    onDuel = { userId -> backStack.add(DuelInvite(userId)) },
                    onOpenDuel = { code -> backStack.add(DuelMatch(code)) },
                    onOpenSettings = { backStack.add(Settings) },
                    onOpenClasses = { backStack.add(Classes) },
                    onOpenInbox = { backStack.add(Inbox) },
                    onAnnouncementAction = followAnnouncement,
                )
            }
            entry<SkyPlace> {
                SkyPlaceRoute(onClose = { backStack.remove(SkyPlace) })
            }
            entry<Settings> {
                WithMainTabs(tab, goToTab) {
                    SettingsRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onSignIn = { backStack.add(SignIn) },
                        onOpenReminder = { backStack.add(Reminder) },
                        onOpenSources = { backStack.add(Sources) },
                        onOpenHelp = { backStack.add(Help) },
                        onOpenLegal = { text -> backStack.add(Legal(text, withTabs = true)) },
                        onOpenClasses = { backStack.add(Classes) },
                        onChangeDistrict = { backStack.add(MapOfLight(choosing = true)) },
                        onDeleteAccount = { backStack.add(DeleteAccount) },
                        onSignedOut = { backStack.startOver() },
                        onChangeLanguage = onChangeLanguage,
                    )
                }
            }
            entry<Classes> {
                WithMainTabs(tab, goToTab) {
                    ClassesRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onJoin = { backStack.add(JoinClass()) },
                        onCreate = { backStack.add(CreateClass) },
                        onSignIn = { backStack.add(SignIn) },
                        onOpenTeaching = { id -> backStack.add(TeacherClass(id)) },
                        onOpenJoined = { id -> backStack.add(StudentClass(id)) },
                    )
                }
            }
            entry<CreateClass> {
                CreateClassRoute(
                    onBack = { backStack.removeLastOrNull() },
                    onCreated = { id -> backStack.replaceTop(ClassCodeKey(id, created = true)) },
                )
            }
            entry<JoinClass> { key ->
                JoinClassRoute(
                    linkCode = key.code,
                    onBack = { backStack.removeLastOrNull() },
                    onJoined = { id -> backStack.replaceTop(StudentClass(id)) },
                )
            }
            entry<ClassCodeKey> { key ->
                ClassCodeRoute(
                    classId = key.classId,
                    justCreated = key.created,
                    onBack = { backStack.removeLastOrNull() },
                    onGoToClass = {
                        // From the class itself the way back is the way there; a new class has no screen yet.
                        if (key.created) backStack.replaceTop(TeacherClass(key.classId)) else backStack.removeLastOrNull()
                    },
                )
            }
            entry<TeacherClass> { key ->
                WithMainTabs(tab, goToTab) {
                    TeacherClassRoute(
                        classId = key.classId,
                        onBack = { backStack.removeLastOrNull() },
                        onShowCode = { backStack.add(ClassCodeKey(key.classId, created = false)) },
                        onOpenMembers = { backStack.add(ClassMembers(key.classId)) },
                        onOpenPlayer = { userId -> backStack.add(Player(userId)) },
                    )
                }
            }
            entry<ClassMembers> { key ->
                WithMainTabs(tab, goToTab) {
                    ClassMembersRoute(
                        classId = key.classId,
                        onBack = { backStack.removeLastOrNull() },
                        onOpenPlayer = { userId -> backStack.add(Player(userId)) },
                        onDuel = { userId -> backStack.add(DuelInvite(userId)) },
                    )
                }
            }
            entry<ClassDoor> { key ->
                ClassDoorRoute(
                    classId = key.classId,
                    onBack = { backStack.removeLastOrNull() },
                    onTeacher = { backStack.replaceTop(TeacherClass(key.classId)) },
                    onStudent = { backStack.replaceTop(StudentClass(key.classId)) },
                )
            }
            entry<StudentClass> { key ->
                WithMainTabs(tab, goToTab) {
                    StudentClassRoute(
                        classId = key.classId,
                        onBack = { backStack.removeLastOrNull() },
                        onOpenLevel = { level -> backStack.add(Level(level)) },
                        onOpenMembers = { backStack.add(ClassMembers(key.classId)) },
                        onOpenPlayer = { userId -> backStack.add(Player(userId)) },
                    )
                }
            }
            entry<Help> {
                WithMainTabs(tab, goToTab) {
                    HelpRoute(onBack = { backStack.removeLastOrNull() })
                }
            }
            entry<Legal> { key ->
                if (key.withTabs) {
                    WithMainTabs(tab, goToTab) { LegalRoute(key.text, onBack = { backStack.removeLastOrNull() }) }
                } else {
                    LegalRoute(key.text, onBack = { backStack.removeLastOrNull() })
                }
            }
            entry<Sources> {
                WithMainTabs(tab, goToTab) {
                    SourcesRoute(onBack = { backStack.removeLastOrNull() })
                }
            }
            entry<DeleteAccount> {
                DeleteAccountRoute(
                    onBack = { backStack.removeLastOrNull() },
                    onDeleted = { backStack.startOver() },
                )
            }
            entry<Inbox> {
                WithMainTabs(tab, goToTab) {
                    InboxRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenMessage = { id -> backStack.add(InboxMessage(id)) },
                        onOpenPlace = { place -> backStack.add(place.screen()) },
                    )
                }
            }
            entry<InboxMessage> { key ->
                WithMainTabs(tab, goToTab) {
                    AnnouncementRoute(
                        id = key.id,
                        onBack = { backStack.removeLastOrNull() },
                        onAction = followAnnouncement,
                    )
                }
            }
            entry<Player> { key ->
                WithMainTabs(tab, goToTab) {
                    PlayerRoute(
                        userId = key.userId,
                        onBack = { backStack.removeLastOrNull() },
                        onDuel = { userId -> backStack.add(DuelInvite(userId)) },
                    )
                }
            }
            entry<Friends> {
                WithMainTabs(tab, goToTab) {
                    FriendsRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenPlayer = { userId -> backStack.add(Player(userId)) },
                        onAddFriend = { backStack.add(AddFriend()) },
                        onDuel = { userId -> backStack.add(DuelInvite(userId)) },
                        onOpenDuel = { code -> backStack.add(DuelMatch(code)) },
                    )
                }
            }
            entry<DuelInvite> { key ->
                DuelInviteRoute(
                    rivalId = key.rivalId,
                    onClose = { backStack.removeLastOrNull() },
                    onSent = { code -> backStack.replaceTop(DuelMatch(code)) },
                    onAddFriend = { backStack.replaceTop(AddFriend()) },
                )
            }
            entry<DuelMatch> { key ->
                DuelRoute(
                    code = key.code,
                    onClose = { backStack.removeLastOrNull() },
                    onOpenDuel = { code -> backStack.replaceTop(DuelMatch(code)) },
                    acceptAtOnce = key.accept,
                )
            }
            entry<AddFriend> { key ->
                WithMainTabs(tab, goToTab) {
                    AddFriendRoute(
                        linkCode = key.code,
                        onBack = { backStack.removeLastOrNull() },
                        onOpenPlayer = { userId -> backStack.add(Player(userId)) },
                    )
                }
            }
            entry<SignIn> {
                SignInRoute(
                    onClose = { backStack.removeLastOrNull() },
                    onOpenTerms = { backStack.add(Legal(LegalText.Terms, withTabs = false)) },
                    onOpenPrivacy = { backStack.add(Legal(LegalText.Privacy, withTabs = false)) },
                    onSignedIn = { profileComplete ->
                        track("sign_in_finished", emptyMap())
                        if (profileComplete) backStack.removeLastOrNull() else backStack.replaceTop(ProfileSetup)
                    },
                )
            }
            entry<ProfileSetup> {
                ProfileSetupRoute(
                    onBack = { backStack.removeLastOrNull() },
                    // The reminder question is asked once, after the first profile.
                    onSaved = { askReminder ->
                        if (askReminder) backStack.replaceTop(Reminder) else backStack.removeLastOrNull()
                    },
                )
            }
            entry<Reminder> {
                ReminderRoute(onDone = { backStack.removeLastOrNull() }, onBack = { backStack.removeLastOrNull() })
            }
            entry<Level> { key ->
                LevelRoute(
                    levelNumber = key.number,
                    onBack = { backStack.removeLastOrNull() },
                    onPlayRound = goIntoRound,
                )
            }
            entry<Round> { key ->
                RoundRoute(
                    levelNumber = key.level,
                    roundNumber = key.round,
                    launchId = key.launchId,
                    onFinished = { attemptId -> backStack.replaceTop(Result(attemptId)) },
                    onLeave = { backStack.removeLastOrNull() },
                )
            }
            entry<Result> { key ->
                ResultRoute(
                    attemptId = key.attemptId,
                    onPlayRound = { level, round -> backStack.replaceTop(newRound(level, round)) },
                    onReview = { backStack.add(Review(key.attemptId)) },
                    onBackToLevel = { backStack.removeLastOrNull() },
                    onOpenLevel = { level -> backStack.openNextLevel(level) },
                    onOpenMap = { backStack.add(MapOfLight()) },
                    onLightArrives = { added, next ->
                        when (next) {
                            AfterLight.Back -> backStack.replaceTop(MapOfLight(added))
                            is AfterLight.OpenLevel -> {
                                backStack.openNextLevel(next.level)
                                backStack.add(MapOfLight(added))
                            }
                            is AfterLight.PlayRound -> backStack.replaceTop(MapOfLight(added, thenLevel = next.level, thenRound = next.round))
                        }
                    },
                )
            }
            entry<Mistakes> {
                WithMainTabs(tab, goToTab) {
                    MistakesRoute(
                        onPractice = { level -> backStack.add(Practice(level)) },
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
            }
            entry<OfficeCard> { key ->
                WithMainTabs(tab, goToTab) {
                    OfficeCardRoute(officeKey = key.key, onClose = { backStack.removeLastOrNull() })
                }
            }
            entry<OfficeDirectory> {
                WithMainTabs(tab, goToTab) {
                    OfficeDirectoryRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenOffice = { key -> backStack.add(OfficeCard(key)) },
                    )
                }
            }
            entry<Shop> {
                WithMainTabs(tab, goToTab) {
                    ShopRoute(onBack = { backStack.removeLastOrNull() })
                }
            }
            entry<Streak> {
                WithMainTabs(tab, goToTab) {
                    StreakRoute(
                        onBack = { backStack.removeLastOrNull() },
                        onOpenShop = { backStack.add(Shop) },
                        onOpenReminder = { backStack.add(Reminder) },
                        onPlay = { goToTab(TAB_HOME) },
                    )
                }
            }
            entry<NationalEvent> {
                EventRoute(
                    onClose = { backStack.removeLastOrNull() },
                    onOpenPlayer = { userId -> backStack.add(Player(userId)) },
                )
            }
            entry<DailyChallenge> {
                DailyRoute(
                    onClose = { backStack.removeLastOrNull() },
                    onOpenMap = { backStack.add(MapOfLight()) },
                    onLightArrives = { added -> backStack.replaceTop(MapOfLight(added)) },
                )
            }
            entry<MapOfLight> { key ->
                val level = key.thenLevel
                val round = key.thenRound
                LightMapRoute(
                    added = key.added,
                    choosing = key.choosing,
                    onClose = { backStack.removeLastOrNull() },
                    onPlay = { goToTab(TAB_HOME) },
                    onOpenEvent = { backStack.replaceTop(NationalEvent) },
                    onGoOn = {
                        if (level != null && round != null) backStack.replaceTop(newRound(level, round)) else backStack.removeLastOrNull()
                    },
                )
            }
            entry<Practice> { key ->
                PracticeRoute(levelNumber = key.level, onClose = { backStack.removeLastOrNull() })
            }
            entry<Review> { key ->
                ReviewRoute(
                    attemptId = key.attemptId,
                    onClose = { backStack.removeLastOrNull() },
                    onPractice = { level -> backStack.replaceTop(Practice(level)) },
                )
            }
        },
    )

    intoRound?.let { next ->
        CloudCurtain(
            title = stringResource(R.string.round_ahead, localDigits(next.round.round)),
            line = stringResource(R.string.round_ahead_time, localDigits(next.minutes)),
            onClosed = { backStack.add(next.round) },
            onGone = { intoRound = null },
        )
    }
}

/** The screen a link leads to. */
private fun AppLink.screen(): NavKey = when (this) {
    is AppLink.Duel -> DuelMatch(code, accept)
    is AppLink.JoinClass -> JoinClass(code)
    is AppLink.Friend -> AddFriend(code)
    AppLink.Friends -> Friends
    AppLink.Inbox -> Inbox
    is AppLink.Player -> Player(userId)
    is AppLink.Classroom -> ClassDoor(classId)
    AppLink.Daily -> DailyChallenge
    AppLink.Event -> NationalEvent
    is AppLink.Round -> Round(level, round, launchId)
}

/** What a screen shows that a notification could tell of too. */
private fun NavKey.place(): AppLink? = when (this) {
    is DuelMatch -> AppLink.Duel(code)
    is Player -> AppLink.Player(userId)
    is TeacherClass -> AppLink.Classroom(classId)
    is StudentClass -> AppLink.Classroom(classId)
    is ClassMembers -> AppLink.Classroom(classId)
    Friends -> AppLink.Friends
    else -> null
}

private fun AppLink.kind(): String = when (this) {
    AppLink.Friends -> "push_friends"
    AppLink.Inbox -> "push_inbox"
    is AppLink.Player -> "push_player"
    is AppLink.Classroom -> "push_class"
    is AppLink.Duel -> "duel"
    is AppLink.JoinClass -> "class"
    is AppLink.Friend -> "friend"
    AppLink.Daily -> "push_daily"
    AppLink.Event -> "push_event"
    is AppLink.Round -> "round_notice"
}

/**
 * The name a screen has in the usage figures. Written out here, because the names of
 * the classes are shortened in the released app.
 */
private fun NavKey.screenName(): String = when (this) {
    Splash -> "splash"
    Onboarding -> "onboarding"
    Home -> "home"
    SignIn -> "sign_in"
    ProfileSetup -> "profile_setup"
    Reminder -> "reminder"
    is Level -> "level"
    is Round -> "round"
    is Result -> "result"
    is Review -> "review"
    Mistakes -> "mistakes"
    is OfficeCard -> "office_card"
    OfficeDirectory -> "office_directory"
    Shop -> "shop"
    Streak -> "streak"
    DailyChallenge -> "daily"
    is MapOfLight -> "map"
    NationalEvent -> "event"
    is Player -> "player"
    is AddFriend -> "add_friend"
    is DuelInvite -> "duel_invite"
    is DuelMatch -> "duel"
    is Practice -> "practice"
    Settings -> "settings"
    Help -> "help"
    Sources -> "sources"
    is Legal -> if (text == LegalText.Privacy) "privacy" else "terms"
    DeleteAccount -> "delete_account"
    Inbox -> "inbox"
    is InboxMessage -> "inbox_message"
    Classes -> "classes"
    CreateClass -> "create_class"
    is JoinClass -> "join_class"
    is ClassCodeKey -> "class_code"
    is TeacherClass -> "teacher_class"
    is StudentClass -> "student_class"
    is ClassMembers -> "class_members"
    is ClassDoor -> "class_door"
    Friends -> "friends"
    else -> "other"
}

/** The result on top leaves, and the level under it gives way to the next one. */
private fun NavBackStack<NavKey>.openNextLevel(number: Int) {
    removeLastOrNull()
    if (lastOrNull() is Level) replaceTop(Level(number)) else add(Level(number))
}

/** A round the player is on the way to, and how long it takes. */
private class IntoRound(val round: Round, val minutes: Int)

private fun newRound(level: Int, round: Int) = Round(level, round, UUID.randomUUID().toString())

/** Closes every screen above the home screen. */
private fun NavBackStack<NavKey>.backToHome() {
    while (size > 1 && last() !is Home) removeAt(lastIndex)
}

/** The account on this phone changed: every screen closes and the app opens again from the start. */
private fun NavBackStack<NavKey>.startOver() {
    add(Splash)
    while (size > 1) removeAt(0)
}

// The finished screen leaves the stack, so back from its replacement goes to the level.
private fun NavBackStack<NavKey>.replaceTop(key: NavKey) {
    this[lastIndex] = key
}
