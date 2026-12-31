package ir.freemovie.remote

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.freemovie.remote.data.ConnectionStatus
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.ui.screens.AdvancedRemoteScreen
import ir.freemovie.remote.ui.screens.AppsRemoteScreen
import ir.freemovie.remote.ui.screens.ConnectScreen
import ir.freemovie.remote.ui.screens.DiscoverScreen
import ir.freemovie.remote.ui.screens.PlayerScreen
import ir.freemovie.remote.ui.screens.RemoteScreen
import ir.freemovie.remote.ui.theme.FmColors
import ir.freemovie.remote.ui.theme.FreeMovieRemoteTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val viewModel: RemoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handlePairIntent(intent)
        setContent {
            val state by viewModel.uiState.collectAsState()
            FreeMovieRemoteTheme(oledMode = state.oledMode) {
                FreeMovieRemoteApp(viewModel, state)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePairIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.recheckConnectionNow()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val st = viewModel.uiState.value
        if (st.hardwareVolumeEnabled && st.connection != null && !st.touchLocked) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    viewModel.playback("volume_up")
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    viewModel.playback("volume_down")
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun handlePairIntent(intent: Intent?) {
        val uriString = intent?.data?.toString() ?: return
        val parsed = RemoteFormatters.parsePairUri(uriString) ?: return
        viewModel.pair(parsed.host, parsed.port.toString(), parsed.pin)
    }
}

@Composable
private fun FreeMovieRemoteApp(
    viewModel: RemoteViewModel,
    state: RemoteUiState,
) {
    var selectedTab by remember { mutableIntStateOf(if (state.connection == null) 4 else 0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    val topBarBg = if (state.oledMode) Color(0xFF0A0A0A) else FmColors.SurfaceDeep
    val mainBg = if (state.oledMode) FmColors.OledBlack else FmColors.Background
    val isFullScreenAdvanced = selectedTab == 0 && state.remoteMode == RemoteMode.ADVANCED

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = mainBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.fillMaxWidth().background(topBarBg)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isFullScreenAdvanced) 12.dp else 16.dp,
                                vertical = if (isFullScreenAdvanced) 6.dp else 10.dp,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val dotColor = when (state.connectionStatus) {
                            ConnectionStatus.ONLINE -> FmColors.Success
                            ConnectionStatus.CHECKING -> FmColors.Accent
                            ConnectionStatus.OFFLINE, ConnectionStatus.UNPAIRED -> FmColors.Danger
                        }
                        val statusText = when (state.connectionStatus) {
                            ConnectionStatus.ONLINE -> stringResource(R.string.status_online)
                            ConnectionStatus.CHECKING -> stringResource(R.string.status_checking)
                            ConnectionStatus.OFFLINE -> stringResource(R.string.status_offline)
                            ConnectionStatus.UNPAIRED -> stringResource(R.string.status_disconnected)
                        }

                        // Connection status pill (doubles as TV name & shortcut to Connect)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTab = 4 }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Column {
                                Text(
                                    text = state.connection?.tvName ?: stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = if (isFullScreenAdvanced) 13.sp else 15.sp,
                                    ),
                                    color = if (state.connectionStatus == ConnectionStatus.OFFLINE) FmColors.Danger else FmColors.AccentBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!isFullScreenAdvanced) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.connectionStatus == ConnectionStatus.OFFLINE) FmColors.Danger else FmColors.TextMuted,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        // Simple / Advanced Segmented Mode Switcher
                        if (state.connection != null) {
                            RemoteModeSwitcher(
                                mode = state.remoteMode,
                                onSelect = { mode ->
                                    viewModel.setRemoteMode(mode)
                                    if (mode == RemoteMode.ADVANCED) {
                                        selectedTab = 0
                                    }
                                },
                            )
                        }

                        IconButton(
                            onClick = viewModel::toggleTouchLock,
                            modifier = Modifier.size(if (isFullScreenAdvanced) 34.dp else 40.dp),
                        ) {
                            Icon(
                                imageVector = if (state.touchLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "قفل تاچ",
                                tint = if (state.touchLocked) FmColors.AccentBright else FmColors.TextMuted,
                                modifier = Modifier.size(if (isFullScreenAdvanced) 19.dp else 22.dp),
                            )
                        }
                    }

                    // Persistent alert banner whenever the paired TV goes offline
                    val activeConn = state.connection
                    if (activeConn != null && state.connectionStatus == ConnectionStatus.OFFLINE) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(FmColors.Danger.copy(alpha = 0.16f))
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = FmColors.Danger,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.status_disconnected_banner, activeConn.tvName),
                                style = MaterialTheme.typography.labelSmall,
                                color = FmColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(FmColors.Danger.copy(alpha = 0.25f))
                                    .clickable { viewModel.recheckConnectionNow() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = FmColors.TextPrimary,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = stringResource(R.string.status_retry),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FmColors.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!isFullScreenAdvanced) {
                    NavigationBar(containerColor = topBarBg) {
                        val tabs = listOf(
                            Triple(0, R.string.tab_remote, Icons.Rounded.Gamepad),
                            Triple(1, R.string.tab_player, Icons.Rounded.PlayCircle),
                            Triple(2, R.string.tab_apps, Icons.Rounded.Apps),
                            Triple(3, R.string.tab_discover, Icons.Rounded.Explore),
                            Triple(4, R.string.tab_connect, Icons.Rounded.Cast),
                        )
                        tabs.forEach { (idx, labelRes, icon) ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(icon, contentDescription = stringResource(labelRes)) },
                                label = { Text(stringResource(labelRes), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = FmColors.Background,
                                    selectedTextColor = FmColors.AccentBright,
                                    indicatorColor = FmColors.Accent,
                                    unselectedIconColor = FmColors.TextMuted,
                                    unselectedTextColor = FmColors.TextMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (selectedTab) {
                    0 -> if (state.remoteMode == RemoteMode.ADVANCED) {
                        AdvancedRemoteScreen(
                            state = state,
                            onDpad = viewModel::sendDpad,
                            onNavigateTv = viewModel::navigateTv,
                            onSendText = { viewModel.sendText(it, submit = true) },
                            onKeyAction = { action -> viewModel.sendText("", submit = false, keyAction = action) },
                            onPlayback = viewModel::playback,
                            onSleepTimer = viewModel::startSleepTimer,
                            onTogglePrivateListening = viewModel::togglePrivateListening,
                            onUploadSubtitle = viewModel::uploadSubtitle,
                            onOpenDiscover = { selectedTab = 3 },
                        )
                    } else {
                        RemoteScreen(
                            state = state,
                            onDpad = viewModel::sendDpad,
                            onNavigateTv = viewModel::navigateTv,
                            onSendText = { viewModel.sendText(it, submit = true) },
                            onKeyAction = { action -> viewModel.sendText("", submit = false, keyAction = action) },
                            onPlayback = { action -> viewModel.playback(action) },
                            onSwitchToAdvanced = { viewModel.setRemoteMode(RemoteMode.ADVANCED) },
                        )
                    }
                    1 -> PlayerScreen(
                        state = state,
                        onPlayback = viewModel::playback,
                        onSleepTimer = viewModel::startSleepTimer,
                        onTogglePrivateListening = viewModel::togglePrivateListening,
                        onUploadSubtitle = viewModel::uploadSubtitle,
                        onModifyQueue = viewModel::modifyQueue,
                    )
                    2 -> AppsRemoteScreen(
                        state = state,
                        onRefreshApps = viewModel::loadTvApps,
                        onLaunchApp = viewModel::launchTvApp,
                        onLaunchDeepLink = viewModel::launchDeepLink,
                        onStartPairing = viewModel::startSystemPairing,
                        onSubmitPin = viewModel::submitSystemPairingPin,
                        onCancelPairing = viewModel::cancelSystemPairing,
                        onConnectSystem = viewModel::connectSystemRemote,
                        onForgetSystem = viewModel::forgetSystemPairing,
                        onSendKey = viewModel::sendSystemKey,
                        onSendText = viewModel::sendSystemText,
                    )
                    3 -> DiscoverScreen(
                        state = state,
                        onSearch = viewModel::searchCatalog,
                        onRefresh = viewModel::loadTrending,
                        onSelectTitle = viewModel::openTitleSheet,
                        onDismissSheet = viewModel::closeTitleSheet,
                        onCastDetail = viewModel::castDetail,
                        onCastStream = { item, url, season, ep ->
                            viewModel.castStream(item, url, season, ep)
                            selectedTab = 1
                        },
                        onAddToQueue = { q -> viewModel.modifyQueue("add", item = q) },
                    )
                    4 -> ConnectScreen(
                        state = state,
                        onScan = viewModel::startScan,
                        onPair = viewModel::pair,
                        onSwitchTv = viewModel::switchTv,
                        onRemoveTv = viewModel::removeSavedTv,
                        onDisconnect = viewModel::disconnect,
                        onToggleOled = viewModel::toggleOledMode,
                        onToggleHardwareVolume = viewModel::toggleHardwareVolume,
                        onDismissUpdates = viewModel::dismissUpdatesForWeek,
                        onCheckUpdates = { viewModel.checkForUpdates(force = true) },
                    )
                }
            }
        }

        // Touch lock overlay
        if (state.touchLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD9000000))
                    .clickable(enabled = true, onClick = {}),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Lock, null, tint = FmColors.AccentBright, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("تاچ قفل است", style = MaterialTheme.typography.titleLarge, color = FmColors.TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text("برای جلوگیری از لمس تصادفی روی مبل", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = viewModel::toggleTouchLock,
                        colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.LockOpen, null)
                        Spacer(Modifier.size(6.dp))
                        Text("باز کردن قفل")
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteModeSwitcher(
    mode: RemoteMode,
    onSelect: (RemoteMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FmColors.Surface)
            .border(1.dp, FmColors.Border.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(
            RemoteMode.SIMPLE to stringResource(R.string.remote_layout_simple),
            RemoteMode.ADVANCED to stringResource(R.string.remote_layout_advanced),
        ).forEach { (itemMode, label) ->
            val selected = mode == itemMode
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) FmColors.Accent else Color.Transparent)
                    .clickable { onSelect(itemMode) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) FmColors.Background else FmColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}
