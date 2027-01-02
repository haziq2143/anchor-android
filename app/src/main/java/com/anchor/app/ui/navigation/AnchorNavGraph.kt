package com.anchor.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.anchor.app.ui.screens.*
import com.anchor.app.ui.theme.AnchorColors
import com.anchor.app.ui.viewmodel.MainViewModel

private data class AnchorTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val ANCHOR_TABS = listOf(
    AnchorTab("home", "Home", Icons.Default.Home),
    AnchorTab("focus", "Focus", Icons.Default.Timer),
    AnchorTab("lomba", "Lomba", Icons.Default.EmojiEvents),
    AnchorTab("insights", "Insights", Icons.Default.Insights),
    AnchorTab("settings", "Settings", Icons.Default.Settings)
)

@Composable
fun AnchorNavGraph(viewModel: MainViewModel, initialRoute: String? = null) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"
    val snackbarHostState = remember { SnackbarHostState() }
    val showBottomBar = currentRoute != "dzikir" && currentRoute != "urge" && currentRoute != "companion"

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val todayFocus by viewModel.todayFocus.collectAsStateWithLifecycle()
    val backlog by viewModel.backlog.collectAsStateWithLifecycle()
    val allDailyFocus by viewModel.allDailyFocus.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val brainDump by viewModel.brainDump.collectAsStateWithLifecycle()
    val competitions by viewModel.competitions.collectAsStateWithLifecycle()
    val triggerJournal by viewModel.triggerJournal.collectAsStateWithLifecycle()
    val timeCapsules by viewModel.timeCapsules.collectAsStateWithLifecycle()
    val memories by viewModel.memoryVault.collectAsStateWithLifecycle()
    val totalXp by viewModel.totalXp.collectAsStateWithLifecycle()
    val xpLogs by viewModel.xpLogs.collectAsStateWithLifecycle()
    val todayEnergy by viewModel.todayEnergy.collectAsStateWithLifecycle()
    val weeklyCheckpoints by viewModel.weeklyCheckpoints.collectAsStateWithLifecycle()
    val dzikirLogs by viewModel.dzikirLogs.collectAsStateWithLifecycle()
    val companionMessages by viewModel.companionMessages.collectAsStateWithLifecycle()
    val isCompanionTyping by viewModel.isCompanionTyping.collectAsStateWithLifecycle()
    val timerState by viewModel.focusTimer.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(statusMsg) {
        statusMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        if (route == "dzikir" || route == "urge" || route == "companion") {
            navController.navigate(route) {
                launchSingleTop = true
            }
        } else {
            navController.navigate(route) {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(initialRoute) {
        if (!initialRoute.isNullOrBlank()) {
            navigateTab(initialRoute)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AnchorColors.Bg, AnchorColors.BgBottom)))
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(
                    snackbarHostState,
                    modifier = Modifier.padding(bottom = if (showBottomBar) 84.dp else 16.dp)
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = if (showBottomBar) 78.dp else 0.dp
                ),
                enterTransition = { fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 28 } },
                exitTransition = { fadeOut(tween(160)) }
            ) {
                composable("home") {
                    HomeScreen(
                        settings = settings,
                        todayEnergy = todayEnergy,
                        todayFocus = todayFocus,
                        memories = memories,
                        totalXp = totalXp,
                        totalDzikir = dzikirLogs.sumOf { it.astaghfirullahCount + it.subhanallahCount + it.tahlilCount },
                        onSaveEnergy = { viewModel.saveEnergyCheckIn(it) },
                        onTriggerSos = { viewModel.triggerSosLockout() },
                        onToggleSafeMode = { viewModel.toggleSafeMode(it) },
                        onResetStreak = { trig, ref -> viewModel.resetStreakWithReflection(trig, ref) },
                        onUpdateStreakStart = { newStart ->
                            viewModel.updateSettings { it.copy(streakStartMillis = newStart) }
                        },
                        onAddMemory = { content, uri -> viewModel.addMemory(content, uri) },
                        onAddReward = { t, type, v, n -> viewModel.addMilestoneReward(t, type, v, n) },
                        onClaimReward = { id -> viewModel.claimMilestoneReward(id) },
                        onUpdateWhy = { title, label, dateMs -> viewModel.updateWhyCard(title, label, dateMs) },
                        onToggleFocus = { viewModel.toggleDailyFocus(it) },
                        onNavigateToTab = navigateTab
                    )
                }
                composable("focus") {
                    FocusScreen(
                        settings = settings,
                        timerState = timerState,
                        todayFocus = todayFocus,
                        backlog = backlog,
                        habits = habits,
                        brainDump = brainDump,
                        competitions = competitions,
                        onStartFocus = { mins, taskId, title, compId ->
                            viewModel.startFocusSession(mins, taskId = taskId, taskTitle = title, competitionId = compId)
                        },
                        onStartRunMode = { viewModel.startRunPrepMode() },
                        onStartAntiMager = { viewModel.startAntiMager() },
                        onPauseResume = { viewModel.pauseOrResumeFocus() },
                        onStopFocus = { viewModel.stopFocusSession() },
                        onDismissAntiMager = { viewModel.dismissAntiMagerPrompt() },
                        onStartGrounding = { viewModel.startGrounding() },
                        onStopGrounding = { viewModel.stopGrounding() },
                        onSelectAmbient = { viewModel.setAmbientSound(it) },
                        onAddDailyFocus = { t, m, s, e, c -> viewModel.addDailyFocus(t, m, s, e, c) },
                        onToggleDailyFocus = { viewModel.toggleDailyFocus(it) },
                        onDeleteDailyFocus = { viewModel.deleteDailyFocus(it) },
                        onAddBacklog = { t, n, m -> viewModel.addBacklog(t, n, m) },
                        onToggleBacklog = { viewModel.toggleBacklog(it) },
                        onDeleteBacklog = { viewModel.deleteBacklog(it) },
                        onAddHabit = { t, r -> viewModel.addHabit(t, r) },
                        onToggleHabit = { viewModel.toggleHabitToday(it) },
                        onUseHabitRest = { viewModel.useHabitRestDay(it) },
                        onDeleteHabit = { viewModel.deleteHabit(it) },
                        onAddBrainDump = { viewModel.addBrainDump(it) },
                        onDeleteBrainDump = { viewModel.deleteBrainDump(it) }
                    )
                }
                composable("lomba") {
                    CompetitionScreen(
                        competitions = competitions,
                        onSaveCompetition = { viewModel.saveCompetition(it) },
                        onDeleteCompetition = { viewModel.deleteCompetition(it) },
                        onShowMessage = { viewModel.showMessage(it) }
                    )
                }
                composable("insights") {
                    InsightsScreen(
                        settings = settings,
                        totalXp = totalXp,
                        xpLogs = xpLogs,
                        triggerJournal = triggerJournal,
                        timeCapsules = timeCapsules,
                        memories = memories,
                        weeklyCheckpoints = weeklyCheckpoints,
                        dzikirLogs = dzikirLogs,
                        allDailyFocus = allDailyFocus,
                        onOpenQuickDzikir = { navController.navigate("dzikir") },
                        onLogTrigger = { t, n, r -> viewModel.logTrigger(t, n, r) },
                        onDeleteTrigger = { viewModel.deleteTrigger(it) },
                        onAddCapsule = { title, content, unlockAt, streak -> viewModel.addTimeCapsule(title, content, unlockAt, streak) },
                        onOpenCapsule = { viewModel.openTimeCapsule(it) },
                        onDeleteCapsule = { viewModel.deleteTimeCapsule(it) },
                        onAddMemory = { content, uri -> viewModel.addMemory(content, uri) },
                        onDeleteMemory = { viewModel.deleteMemory(it) },
                        onSaveCheckpoint = { w, h, p -> viewModel.saveWeeklyCheckpoint(w, h, p) },
                        onAddReward = { t, type, v, n -> viewModel.addMilestoneReward(t, type, v, n) },
                        onUpdateReward = { id, t, type, v, n -> viewModel.updateMilestoneReward(id, t, type, v, n) },
                        onClaimReward = { id -> viewModel.claimMilestoneReward(id) },
                        onDeleteReward = { id -> viewModel.deleteMilestoneReward(id) }
                    )
                }
                composable("dzikir") {
                    DzikirGateScreen(
                        remainingSeconds = 0,
                        cooldownEnabled = settings.dzikirCooldownEnabled,
                        soundEnabledInitial = settings.dzikirSoundEnabled,
                        standaloneMode = true,
                        onCloseStandalone = { navController.popBackStack() },
                        onToggleSound = { enabled ->
                            viewModel.updateSettings { it.copy(dzikirSoundEnabled = enabled) }
                        },
                        onCompleted = {
                            viewModel.logDzikirSession(source = "Mandiri")
                            navController.popBackStack()
                        }
                    )
                }
                composable("urge") {
                    UrgeSurfingScreen(
                        dopamineMenu = settings.dopamineMenu,
                        onCompleteDopamine = { action -> viewModel.completeDopamineAction(action) },
                        onClose = { navController.popBackStack() },
                        onCompleted = { viewModel.logUrgeSurfComplete() }
                    )
                }
                composable("companion") {
                    CompanionChatScreen(
                        settings = settings,
                        messages = companionMessages,
                        isSending = isCompanionTyping,
                        isLockoutOverlay = false,
                        onClose = { navController.popBackStack() },
                        onOpenSettings = {
                            navController.popBackStack()
                            navigateTab("settings")
                        },
                        onSendMessage = { msg -> viewModel.sendCompanionMessage(msg, contextTag = "Home") },
                        onSummarizeToJournal = { asMemory ->
                            viewModel.summarizeChatToJournal(asMemory)
                        },
                        onClearHistory = { viewModel.clearCompanionHistory() }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        settings = settings,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onPickPhoto = { viewModel.setLovedOnePhoto(it) },
                        onPickCompanionAvatar = { viewModel.setCompanionAvatar(it) },
                        onPickVoice = { viewModel.setVoiceNoteFromUri(it) },
                        onSetVoicePath = { viewModel.setVoiceNotePath(it) },
                        onTogglePanicShake = { viewModel.setPanicShakeEnabled(it) },
                        onRequestStrictChange = { type, value, label -> viewModel.requestStrictChange(type, value, label) },
                        onCancelStrictChange = { id -> viewModel.cancelStrictChange(id) },
                        onApplyDueStrictChange = { id -> viewModel.applyDueStrictChange(id) },
                        onShowMessage = { msg -> viewModel.showMessage(msg) },
                        onExportBackup = { viewModel.exportBackup(it) },
                        onImportBackup = { viewModel.importBackup(it) }
                    )
                }
            }
        }

        // Floating Soft-White Pill Bottom Navigation Bar (matching Stitch!)
        if (showBottomBar) {
            FloatingPillBottomBar(
                currentRoute = currentRoute,
                onSelect = navigateTab,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun FloatingPillBottomBar(
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(50), ambientColor = Color(0x1C000000), spotColor = Color(0x1C000000)),
        shape = RoundedCornerShape(50),
        color = AnchorColors.Surface,
        border = BorderStroke(1.dp, AnchorColors.Border.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ANCHOR_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                val bg by animateColorAsState(
                    if (selected) AnchorColors.PrimaryDim else Color.Transparent,
                    tween(240),
                    label = "navPillBg"
                )
                val contentColor by animateColorAsState(
                    if (selected) AnchorColors.Primary else AnchorColors.TextSecondary,
                    tween(240),
                    label = "navPillFg"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "navIconScale"
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab.route) }
                        .padding(horizontal = if (selected) 14.dp else 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp).scale(iconScale)
                    )
                    AnimatedVisibility(visible = selected) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AnchorColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
