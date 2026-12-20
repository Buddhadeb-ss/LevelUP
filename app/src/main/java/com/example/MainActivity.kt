package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.alarms.AlarmScheduler
import com.example.data.AlarmCategory
import com.example.data.DismissChallenge
import com.example.ui.ActiveAlarmChallenge
import com.example.ui.BaseLayerViewModel
import com.example.ui.screens.AlarmChallengeOverlay
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.BaseLayerTheme
import com.example.ui.theme.LocalBaseLayerColors

enum class LevelUpRoute(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY("today", "Today", Icons.Rounded.Today, Icons.Outlined.Today, "nav_today"),
    NOTES("notes", "Notes", Icons.Rounded.NoteAlt, Icons.Outlined.NoteAlt, "nav_notes"),
    ALARMS("alarms", "Alarms", Icons.Rounded.Alarm, Icons.Outlined.Alarm, "nav_alarms"),
    SETTINGS("settings", "Stats", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

class MainActivity : ComponentActivity() {

    private val viewModel: BaseLayerViewModel by viewModels {
        val app = application as BaseLayerApplication
        BaseLayerViewModel.Factory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        handleIncomingAlarmIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val accent = AccentPreset.fromKey(state.preferences.accentPreset)

            BaseLayerTheme(accentPreset = accent) {
                LevelUpApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingAlarmIntent(intent)
    }

    private fun handleIncomingAlarmIntent(intent: Intent?) {
        val alarmId = intent?.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L) ?: -1L
        if (alarmId > 0L) {
            viewModel.triggerAlarmChallenge(
                ActiveAlarmChallenge(
                    alarmId = alarmId,
                    label = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "LevelUP Alarm",
                    categoryKey = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_CATEGORY) ?: AlarmCategory.CUSTOM.key,
                    snoozeMinutes = intent?.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 10) ?: 10,
                    soundEnabled = intent?.getBooleanExtra(AlarmScheduler.EXTRA_SOUND_ENABLED, true) ?: true,
                    vibrationEnabled = intent?.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATION_ENABLED, true) ?: true,
                    challengeKey = intent?.getStringExtra(AlarmScheduler.EXTRA_DISMISS_CHALLENGE) ?: DismissChallenge.MATH.key,
                    difficulty = intent?.getIntExtra(AlarmScheduler.EXTRA_CHALLENGE_DIFFICULTY, 1) ?: 1,
                    isPreview = false
                )
            )
            intent?.removeExtra(AlarmScheduler.EXTRA_ALARM_ID)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }
}

@Composable
private fun LevelUpApp(viewModel: BaseLayerViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LevelUpRoute.TODAY.route
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = LocalBaseLayerColors.current
    var pendingNoteOpenId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp
                        ) {
                            LevelUpRoute.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = colors.textMuted,
                                        unselectedTextColor = colors.textMuted
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            LevelUpRoute.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = colors.textMuted,
                                        unselectedTextColor = colors.textMuted
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = LevelUpRoute.TODAY.route,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(LevelUpRoute.TODAY.route) {
                            TodayScreen(
                                state = state,
                                onToggleExamPause = viewModel::toggleExamPauseMode,
                                onToggleAnchor = viewModel::toggleAnchor,
                                onSaveAnchor = viewModel::saveAnchor,
                                onDeleteAnchor = viewModel::deleteAnchor,
                                onMoveAnchorToWeekend = viewModel::moveAnchorToWeekend,
                                onToggleCatchUp = viewModel::toggleCatchUp,
                                onRescheduleCatchUp = viewModel::rescheduleCatchUp,
                                onDeleteCatchUp = viewModel::deleteCatchUp,
                                onOpenNote = { id ->
                                    pendingNoteOpenId = id
                                    navigateTo(LevelUpRoute.NOTES.route)
                                },
                                onOpenAlarms = { navigateTo(LevelUpRoute.ALARMS.route) },
                                onPreviewAlarm = viewModel::previewAlarmChallenge
                            )
                        }
                        composable(LevelUpRoute.NOTES.route) {
                            NotesScreen(
                                state = state,
                                openEditorForNoteId = pendingNoteOpenId,
                                onClearOpenRequest = { pendingNoteOpenId = null },
                                onSaveNote = viewModel::saveNote,
                                onTogglePin = viewModel::toggleNotePin,
                                onDeleteNote = viewModel::deleteNote,
                                onNotify = viewModel::notifyMessage
                            )
                        }
                        composable(LevelUpRoute.ALARMS.route) {
                            AlarmsScreen(
                                state = state,
                                onToggleExamPause = viewModel::toggleExamPauseMode,
                                onSaveAlarm = viewModel::saveAlarm,
                                onToggleAlarm = viewModel::toggleAlarmEnabled,
                                onToggleKeepInExamPause = viewModel::toggleAlarmKeepInExamPause,
                                onPreviewChallenge = viewModel::previewAlarmChallenge,
                                onDeleteAlarm = viewModel::deleteAlarm,
                                onNotify = viewModel::notifyMessage
                            )
                        }
                        composable(LevelUpRoute.SETTINGS.route) {
                            SettingsScreen(
                                state = state,
                                onSetExamPauseMode = viewModel::setExamPauseMode,
                                onSetAccentPreset = viewModel::setAccentPreset,
                                onSetDefaultSnooze = viewModel::setDefaultSnoozeMinutes,
                                onSaveAnchor = viewModel::saveAnchor,
                                onDeleteAnchor = viewModel::deleteAnchor,
                                onExportBackupJson = viewModel::exportBackupJson,
                                onImportBackupJson = viewModel::importBackupJson,
                                onResetToDefaults = viewModel::resetToDefaults,
                                onNotify = viewModel::notifyMessage
                            )
                        }
                    }
                }
            }
        }

        // Full-screen interactive Alarm Dismiss Challenge overlay
        val activeChallenge = state.activeChallenge
        if (activeChallenge != null) {
            AlarmChallengeOverlay(
                challenge = activeChallenge,
                onDismissSolved = viewModel::completeActiveAlarmChallenge,
                onSnooze = viewModel::snoozeActiveAlarm
            )
        }
    }
}
