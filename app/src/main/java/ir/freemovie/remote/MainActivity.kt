package ir.freemovie.remote

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import ir.freemovie.remote.data.RemoteFormatters
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ir.freemovie.remote.ui.screens.ConnectScreen
import ir.freemovie.remote.ui.screens.DiscoverScreen
import ir.freemovie.remote.ui.screens.PlayerScreen
import ir.freemovie.remote.ui.screens.RemoteScreen
import ir.freemovie.remote.ui.theme.FmColors
import ir.freemovie.remote.ui.theme.FreeMovieRemoteTheme

class MainActivity : ComponentActivity() {
    private val viewModel: RemoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handlePairIntent(intent)
        setContent {
            FreeMovieRemoteTheme {
                FreeMovieRemoteApp(viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePairIntent(intent)
    }

    private fun handlePairIntent(intent: Intent?) {
        val uriString = intent?.data?.toString() ?: return
        val parsed = RemoteFormatters.parsePairUri(uriString) ?: return
        viewModel.pair(parsed.host, parsed.port.toString(), parsed.pin)
    }
}

@Composable
private fun FreeMovieRemoteApp(viewModel: RemoteViewModel) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(if (state.connection == null) 3 else 0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    Scaffold(
        containerColor = FmColors.Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FmColors.SurfaceDeep)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = FmColors.AccentBright,
                    )
                    Text(
                        text = state.connection?.let {
                            stringResource(R.string.status_connected, it.tvName)
                        } ?: stringResource(R.string.status_disconnected),
                        style = MaterialTheme.typography.labelSmall,
                        color = FmColors.TextMuted,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (state.connectedOnline) FmColors.Surface else FmColors.AccentSoft)
                        .clickable { selectedTab = 3 }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (state.connectedOnline) FmColors.Success else FmColors.Accent),
                        )
                        Text(
                            text = if (state.connectedOnline) "آنلاین" else stringResource(R.string.status_go_connect),
                            style = MaterialTheme.typography.labelSmall,
                            color = FmColors.TextPrimary,
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = FmColors.SurfaceDeep) {
                val tabs = listOf(
                    Triple(0, R.string.tab_remote, Icons.Rounded.Gamepad),
                    Triple(1, R.string.tab_player, Icons.Rounded.PlayCircle),
                    Triple(2, R.string.tab_discover, Icons.Rounded.Explore),
                    Triple(3, R.string.tab_connect, Icons.Rounded.Cast),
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
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (selectedTab) {
                0 -> RemoteScreen(
                    state = state,
                    onDpad = viewModel::sendDpad,
                    onNavigateTv = viewModel::navigateTv,
                    onSendText = { viewModel.sendText(it, submit = true) },
                    onPlayback = { action -> viewModel.playback(action) },
                )
                1 -> PlayerScreen(
                    state = state,
                    onPlayback = viewModel::playback,
                    onSleepTimer = viewModel::startSleepTimer,
                )
                2 -> DiscoverScreen(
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
                )
                3 -> ConnectScreen(
                    state = state,
                    onScan = viewModel::startScan,
                    onPair = { host, port, pin ->
                        viewModel.pair(host, port, pin)
                    },
                    onDisconnect = viewModel::disconnect,
                )
            }
        }
    }
}
