package com.voiceos.app.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.voiceos.app.VoiceOSViewModel
import com.voiceos.app.features.commands.CommandsScreen
import com.voiceos.app.features.history.HistoryScreen
import com.voiceos.app.features.home.HomeScreen
import com.voiceos.app.features.settings.SettingsScreen
import com.voiceos.app.ui.theme.CyanGlow
import com.voiceos.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

enum class VoiceOSDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home),
    COMMANDS("commands", "Commands", Icons.Rounded.Apps),
    HISTORY("history", "History", Icons.Rounded.History),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun VoiceOSAppShell(
    viewModel: VoiceOSViewModel = viewModel()
) {
    val destinations = VoiceOSDestination.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val coroutineScope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsState()
    val historyItems by viewModel.historyItems.collectAsState()
    val shortcuts by viewModel.shortcuts.collectAsState()

    Scaffold(
        containerColor = Color(0xFF06090F),
        bottomBar = {
            // Floating Frosted-Glass Pill Dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color(0xDD111827),
                    border = BorderStroke(1.dp, Color(0x2E67E8F9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        destinations.forEachIndexed { index, destination ->
                            val selected = pagerState.currentPage == index
                            val tint = if (selected) CyanGlow else TextSecondary
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        coroutineScope.launch {
                                            pagerState.scrollToPage(index)
                                        }
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = destination.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) { page ->
            when (destinations[page]) {
                VoiceOSDestination.HOME -> {
                    HomeScreen(
                        uiState = uiState,
                        onMicPermissionResult = viewModel::onMicPermissionResult,
                        onContactsPermissionResult = viewModel::onContactsPermissionResult,
                        onCallPhonePermissionResult = viewModel::onCallPhonePermissionResult,
                        onToggleListening = viewModel::toggleListening,
                        onConfirmContactAction = viewModel::confirmPendingContactAction,
                        onDismissContactAction = viewModel::dismissPendingContactAction,
                        onUndoClick = viewModel::undoLastAction,
                        onQuickCommandClick = viewModel::submitTextCommand
                    )
                }
                VoiceOSDestination.COMMANDS -> {
                    CommandsScreen(
                        shortcuts = shortcuts,
                        onAddShortcut = viewModel::addShortcut,
                        onDeleteShortcut = viewModel::deleteShortcut,
                        onRunCommand = { cmd ->
                            viewModel.submitTextCommand(cmd)
                            coroutineScope.launch {
                                pagerState.scrollToPage(0)
                            }
                        }
                    )
                }
                VoiceOSDestination.HISTORY -> {
                    HistoryScreen(
                        historyItems = historyItems,
                        onDeleteItem = viewModel::deleteHistoryItem,
                        onClearAll = viewModel::clearHistory
                    )
                }
                VoiceOSDestination.SETTINGS -> {
                    SettingsScreen(
                        uiState = uiState,
                        onSelectLanguage = viewModel::setLanguage,
                        onSetTtsEnabled = viewModel::setTtsEnabled,
                        onSetSpeechRate = viewModel::setSpeechRate,
                        onSetVoiceGender = viewModel::setVoiceGender,
                        onSetSoundAndHaptics = viewModel::setSoundAndHapticsEnabled,
                        onSetWakeWordEnabled = viewModel::setWakeWordEnabled,
                        onSaveWakeWordPhrase = viewModel::updateWakeWordPhrase,
                        onSetBackgroundShakeFlashlight = viewModel::setBackgroundShakeFlashlight,
                        onSetFloatingOrbEnabled = viewModel::setFloatingOrbEnabled,
                        onSetShowQuickCommandChips = viewModel::setShowQuickCommandChips,
                        onSetShakeAction = viewModel::setShakeAction,
                        onOpenAccessibilitySettings = viewModel::openAccessibilitySettings,
                        onOpenDefaultAssistantSettings = viewModel::openDefaultAssistantSettings,
                        onMicPermissionResult = viewModel::onMicPermissionResult,
                        onNotificationPermissionResult = viewModel::onNotificationPermissionResult,
                        onClearHistory = viewModel::clearHistory
                    )
                }
            }
        }
    }
}
