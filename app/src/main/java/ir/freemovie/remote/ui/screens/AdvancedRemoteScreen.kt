package ir.freemovie.remote.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.freemovie.remote.R
import ir.freemovie.remote.RemoteUiState
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.ui.theme.FmColors
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private enum class ProSheet { NONE, KEYBOARD, SUBTITLE, XRAY, SLEEP }

/**
 * Single-screen vertical hardware-style remote control.
 * All essential navigation, playback, volume, episode, subtitle, speed, bookmark,
 * X-Ray, keyboard, and sleep controls fit on one non-scrolling vertical screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedRemoteScreen(
    state: RemoteUiState,
    onDpad: (String) -> Unit,
    onNavigateTv: (String) -> Unit,
    onSendText: (String) -> Unit,
    onKeyAction: (String) -> Unit,
    onPlayback: (
        action: String,
        valueMs: Long?,
        valueFloat: Float?,
        valueInt: Int?,
        valueStr: String?,
        subSizeSp: Int?,
        subColor: String?,
        subBg: String?,
        subMargin: Int?,
    ) -> Unit,
    onSleepTimer: (Int) -> Unit,
    onTogglePrivateListening: () -> Unit,
    onUploadSubtitle: (name: String, content: String, slot: String) -> Unit,
    onOpenDiscover: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val np = state.tvState.nowPlaying
    val maxVol = state.tvState.maxVolume.coerceAtLeast(1)
    val volPct = ((state.tvState.volume.toFloat() / maxVol.toFloat()) * 100f).coerceIn(0f, 100f).roundToInt()

    var touchpadMode by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(ProSheet.NONE) }
    var textInput by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                textInput = spoken
                onSendText(spoken)
                activeSheet = ProSheet.NONE
            }
        }
    }

    val subPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
                val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    ?: uri.lastPathSegment
                    ?: "subtitle.srt"
                if (content.isNotBlank()) {
                    onUploadSubtitle(displayName, content, "primary")
                }
            }
        }
    }

    fun tick(strong: Boolean = false) {
        haptic.performHapticFeedback(
            if (strong) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
        )
    }

    fun send(
        action: String,
        ms: Long? = null,
        flt: Float? = null,
        i: Int? = null,
        str: String? = null,
        subSize: Int? = null,
        subColor: String? = null,
        subBg: String? = null,
        subMargin: Int? = null,
    ) = onPlayback(action, ms, flt, i, str, subSize, subColor, subBg, subMargin)

    val cardColor = if (state.oledMode) Color(0xFF0D0D0D) else FmColors.Surface
    val deepColor = if (state.oledMode) Color(0xFF050505) else FmColors.SurfaceDeep
    val borderColor = if (state.oledMode) Color(0xFF222222) else FmColors.Border

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. Compact Now-Playing & Mini Scrub Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = cardColor,
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
        ) {
            if (np.active) {
                val duration = np.durationMs.coerceAtLeast(1L)
                val fraction = (np.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (np.isPlaying) FmColors.Success else FmColors.Accent),
                        )
                        Text(
                            text = np.title.ifBlank { "در حال پخش" },
                            color = FmColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (np.season != null && np.episode != null) {
                            Text(
                                text = "ف${np.season} · ق${np.episode}",
                                color = FmColors.AccentBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Text(
                            text = "${RemoteFormatters.formatDuration(np.positionMs)} / ${RemoteFormatters.formatDuration(np.durationMs)}",
                            color = FmColors.TextMuted,
                            fontSize = 10.sp,
                        )
                    }
                    SlimSeekBar(
                        fraction = fraction,
                        onSeek = { targetFraction ->
                            tick()
                            send("seek_to", ms = (targetFraction * duration).roundToLong())
                        },
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when (state.connectionStatus) {
                                        ir.freemovie.remote.data.ConnectionStatus.ONLINE -> FmColors.Success
                                        ir.freemovie.remote.data.ConnectionStatus.CHECKING -> FmColors.Accent
                                        else -> FmColors.Danger
                                    },
                                ),
                        )
                        Text(
                            text = RemoteFormatters.routeLabel(state.tvState.route),
                            color = FmColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.remote_ready_to_play),
                            color = FmColors.TextMuted,
                            fontSize = 11.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(FmColors.AccentSoft)
                            .clickable {
                                tick()
                                onOpenDiscover()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.remote_discover_short),
                            color = FmColors.AccentBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // 2. Quick TV Route Shortcuts Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Search,
                label = stringResource(R.string.remote_shortcut_search),
                active = state.tvState.route == "search",
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    onNavigateTv("search")
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.CollectionsBookmark,
                label = stringResource(R.string.remote_shortcut_library),
                active = state.tvState.route == "library",
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    onNavigateTv("library")
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Download,
                label = stringResource(R.string.remote_shortcut_downloads),
                active = state.tvState.route == "downloads",
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    onNavigateTv("downloads")
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Casino,
                label = stringResource(R.string.remote_shortcut_roulette),
                active = state.tvState.route == "roulette",
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    onNavigateTv("roulette")
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Explore,
                label = stringResource(R.string.remote_discover_short),
                active = false,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    onOpenDiscover()
                },
            )
        }

        // 3. Flexible Centerpiece: Physical D-Pad or Touchpad (auto-scales to fit zero-scroll screen)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val padSize = minOf(maxWidth, maxHeight).coerceIn(156.dp, 260.dp)
            if (!touchpadMode) {
                ProCircularDpad(
                    size = padSize,
                    surfaceColor = cardColor,
                    wellColor = deepColor,
                    borderColor = borderColor,
                    onKey = { key ->
                        tick(strong = key == "ok")
                        onDpad(key)
                    },
                )
            } else {
                ProTouchpad(
                    height = padSize,
                    surfaceColor = cardColor,
                    borderColor = borderColor,
                    onSwipe = { dir ->
                        tick()
                        onDpad(dir)
                    },
                    onTap = {
                        tick(strong = true)
                        onDpad("ok")
                    },
                )
            }

            // Compact D-pad / Touchpad mode toggle tucked cleanly in top corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(10.dp))
                    .background(deepColor)
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .clickable {
                        tick()
                        touchpadMode = !touchpadMode
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (touchpadMode) Icons.Rounded.TouchApp else Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = FmColors.AccentBright,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(if (touchpadMode) R.string.remote_mode_touch else R.string.remote_mode_dpad),
                        color = FmColors.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        // 4. Primary Hardware System Buttons (Back / Home / Menu / Keyboard)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HardwareKey(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                label = stringResource(R.string.remote_back),
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    onDpad("back")
                },
            )
            HardwareKey(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Home,
                label = stringResource(R.string.remote_home),
                iconTint = FmColors.AccentBright,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick(strong = true)
                    onDpad("home")
                },
            )
            HardwareKey(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Menu,
                label = stringResource(R.string.remote_menu),
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    onDpad("menu")
                },
            )
            HardwareKey(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Keyboard,
                label = stringResource(R.string.remote_keyboard_short),
                iconTint = FmColors.AccentBright,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    activeSheet = ProSheet.KEYBOARD
                },
            )
        }

        // 5. Physical Rocker Deck: Volume Rocker | 2x2 Utility Keys | Skip / Episode Rocker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(122.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Volume Rocker
            VerticalRocker(
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight(),
                surfaceColor = cardColor,
                borderColor = borderColor,
                topIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                topDesc = "افزایش صدا",
                onTop = {
                    tick()
                    send("volume_up")
                },
                centerText = if (state.tvState.isMuted) "بی‌صدا" else "$volPct٪",
                centerColor = if (state.tvState.isMuted) FmColors.Danger else FmColors.AccentBright,
                bottomIcon = Icons.AutoMirrored.Rounded.VolumeDown,
                bottomDesc = "کاهش صدا",
                onBottom = {
                    tick()
                    send("volume_down")
                },
            )

            // 2x2 Utility Matrix
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UtilityMatrixKey(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = Icons.AutoMirrored.Rounded.VolumeOff,
                        label = stringResource(R.string.remote_mute),
                        active = state.tvState.isMuted,
                        activeColor = FmColors.Danger,
                        surfaceColor = cardColor,
                        borderColor = borderColor,
                        onClick = {
                            tick(strong = true)
                            send("mute_toggle")
                        },
                    )
                    UtilityMatrixKey(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = Icons.Rounded.Subtitles,
                        label = stringResource(R.string.player_sub_toggle),
                        active = np.subtitlesEnabled,
                        activeColor = FmColors.Accent,
                        surfaceColor = cardColor,
                        borderColor = borderColor,
                        onClick = {
                            tick()
                            send("subtitle_toggle")
                        },
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UtilityMatrixKey(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = Icons.Rounded.Headphones,
                        label = stringResource(R.string.remote_headphone_short),
                        active = state.privateListeningActive,
                        activeColor = FmColors.Accent,
                        surfaceColor = cardColor,
                        borderColor = borderColor,
                        onClick = {
                            tick(strong = true)
                            onTogglePrivateListening()
                        },
                    )
                    UtilityMatrixKey(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        icon = Icons.Rounded.AspectRatio,
                        label = stringResource(R.string.remote_aspect_short),
                        active = false,
                        activeColor = FmColors.Accent,
                        surfaceColor = cardColor,
                        borderColor = borderColor,
                        onClick = {
                            tick()
                            send("aspect_next")
                        },
                    )
                }
            }

            // Episode / Skip Intro Rocker
            VerticalRocker(
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight(),
                surfaceColor = cardColor,
                borderColor = borderColor,
                topIcon = if (np.hasNextEpisode) Icons.Rounded.SkipNext else Icons.Rounded.FastForward,
                topDesc = if (np.hasNextEpisode) "قسمت بعد" else "+۳۰ ثانیه",
                onTop = {
                    tick()
                    if (np.hasNextEpisode) send("next_episode") else send("seek_by", ms = 30_000L)
                },
                centerText = "تیتراژ",
                centerColor = FmColors.TextPrimary,
                onCenter = {
                    tick(strong = true)
                    send("skip_intro")
                },
                bottomIcon = if (np.hasPrevEpisode) Icons.Rounded.SkipPrevious else Icons.Rounded.FastRewind,
                bottomDesc = if (np.hasPrevEpisode) "قسمت قبل" else "-۳۰ ثانیه",
                onBottom = {
                    tick()
                    if (np.hasPrevEpisode) send("prev_episode") else send("seek_by", ms = -30_000L)
                },
            )
        }

        // 6. Transport Deck (Explicit LTR so rewind is always left, forward is always right)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cardColor,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TransportIconKey(Icons.Rounded.FastRewind, "-30s", FmColors.TextMuted) {
                        tick()
                        send("seek_by", ms = -30_000L)
                    }
                    TransportIconKey(Icons.Rounded.Replay10, "-10s", FmColors.TextPrimary) {
                        tick()
                        send("seek_by", ms = -10_000L)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(FmColors.Accent)
                            .clickable {
                                tick(strong = true)
                                send("toggle")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (np.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "پخش یا مکث",
                            tint = FmColors.Background,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    TransportIconKey(Icons.Rounded.Forward10, "+10s", FmColors.TextPrimary) {
                        tick()
                        send("seek_by", ms = 10_000L)
                    }
                    TransportIconKey(Icons.Rounded.FastForward, "+30s", FmColors.TextMuted) {
                        tick()
                        send("seek_by", ms = 30_000L)
                    }
                    TransportIconKey(Icons.Rounded.Stop, stringResource(R.string.remote_stop_short), FmColors.Danger) {
                        tick(strong = true)
                        send("stop")
                    }
                }
            }
        }

        // 7. Bottom Pro Quick Tools Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Speed,
                label = RemoteFormatters.formatSpeedLabel(np.speed),
                active = kotlin.math.abs(np.speed - 1.0f) >= 0.05f,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    send("speed", flt = RemoteFormatters.nextPlaybackSpeed(np.speed))
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Subtitles,
                label = "زیرنویس+",
                active = !np.externalSubName.isNullOrBlank() || np.subtitleDelayMs != 0L,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    activeSheet = ProSheet.SUBTITLE
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.BookmarkAdd,
                label = stringResource(R.string.player_bookmark),
                active = false,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick(strong = true)
                    send("bookmark_add")
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Info,
                label = "X-Ray",
                active = false,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    activeSheet = ProSheet.XRAY
                },
            )
            ProMiniChip(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Bedtime,
                label = if (state.sleepRemainingSec > 0) {
                    RemoteFormatters.formatDuration(state.sleepRemainingSec * 1000L)
                } else {
                    "خواب"
                },
                active = state.sleepRemainingSec > 0,
                surfaceColor = cardColor,
                borderColor = borderColor,
                onClick = {
                    tick()
                    activeSheet = ProSheet.SLEEP
                },
            )
        }
    }

    // Inline Modal Sheets for power tools (keeps main remote 100% scroll-free!)
    if (activeSheet != ProSheet.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = ProSheet.NONE },
            sheetState = sheetState,
            containerColor = if (state.oledMode) Color(0xFF0E0E0E) else FmColors.Surface,
            contentColor = FmColors.TextPrimary,
        ) {
            when (activeSheet) {
                ProSheet.KEYBOARD -> KeyboardSheetContent(
                    textInput = textInput,
                    onTextChange = { textInput = it },
                    onSend = {
                        if (textInput.isNotBlank()) {
                            onSendText(textInput)
                            textInput = ""
                            activeSheet = ProSheet.NONE
                        }
                    },
                    onVoice = {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "نام فیلم یا سریال را بگویید")
                            }
                            voiceLauncher.launch(intent)
                        }
                    },
                    onKeyAction = onKeyAction,
                )

                ProSheet.SUBTITLE -> SubtitleSheetContent(
                    enabled = np.subtitlesEnabled,
                    externalName = np.externalSubName,
                    delayMs = np.subtitleDelayMs,
                    sizeSp = np.subStyle.sizeSp,
                    color = np.subStyle.color,
                    background = np.subStyle.background,
                    onToggle = { send("subtitle_toggle") },
                    onUpload = { subPicker.launch(arrayOf("*/*")) },
                    onDelay = { delta -> send("subtitle_delay", i = delta) },
                    onStyle = { sz, col, bg -> send("sub_style", subSize = sz, subColor = col, subBg = bg) },
                )

                ProSheet.XRAY -> XraySheetContent(
                    active = np.active,
                    director = np.xray.director,
                    cast = np.xray.cast,
                    overview = np.xray.overview,
                    onToggleTvXray = {
                        send("xray_toggle")
                        activeSheet = ProSheet.NONE
                    },
                )

                ProSheet.SLEEP -> SleepSheetContent(
                    remainingSec = state.sleepRemainingSec,
                    onSelect = { min ->
                        onSleepTimer(min)
                        activeSheet = ProSheet.NONE
                    },
                )

                ProSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun SlimSeekBar(
    fraction: Float,
    onSeek: (Float) -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    val displayFraction = if (dragging) dragFraction else fraction

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(f)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek(dragFraction)
                    },
                    onDragCancel = { dragging = false },
                    onDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(FmColors.Border),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(displayFraction)
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(FmColors.Accent),
        )
    }
}

@Composable
private fun ProCircularDpad(
    size: Dp,
    surfaceColor: Color,
    wellColor: Color,
    borderColor: Color,
    onKey: (String) -> Unit,
) {
    val okSize = (size * 0.36f).coerceIn(60.dp, 92.dp)
    val arrowBox = (size * 0.28f).coerceIn(46.dp, 68.dp)
    val iconSize = (size * 0.16f).coerceIn(26.dp, 38.dp)

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(surfaceColor)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.86f)
                .clip(CircleShape)
                .background(wellColor.copy(alpha = 0.55f))
                .border(1.dp, borderColor.copy(alpha = 0.35f), CircleShape),
        )
        IconButton(
            onClick = { onKey("up") },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = size * 0.03f)
                .size(arrowBox),
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, "بالا", tint = FmColors.TextPrimary, modifier = Modifier.size(iconSize))
        }
        IconButton(
            onClick = { onKey("down") },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = size * 0.03f)
                .size(arrowBox),
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, "پایین", tint = FmColors.TextPrimary, modifier = Modifier.size(iconSize))
        }
        // In RTL, CenterStart is physical right and CenterEnd is physical left
        IconButton(
            onClick = { onKey("right") },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = size * 0.03f)
                .size(arrowBox),
        ) {
            Icon(Icons.Rounded.KeyboardArrowRight, "راست", tint = FmColors.TextPrimary, modifier = Modifier.size(iconSize))
        }
        IconButton(
            onClick = { onKey("left") },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = size * 0.03f)
                .size(arrowBox),
        ) {
            Icon(Icons.Rounded.KeyboardArrowLeft, "چپ", tint = FmColors.TextPrimary, modifier = Modifier.size(iconSize))
        }
        Box(
            modifier = Modifier
                .size(okSize)
                .clip(CircleShape)
                .background(FmColors.Accent)
                .border(2.dp, FmColors.AccentBright.copy(alpha = 0.45f), CircleShape)
                .clickable { onKey("ok") },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "OK",
                color = FmColors.Background,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun ProTouchpad(
    height: Dp,
    surfaceColor: Color,
    borderColor: Color,
    onSwipe: (String) -> Unit,
    onTap: () -> Unit,
) {
    var accX by remember { mutableFloatStateOf(0f) }
    var accY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(24.dp))
            .background(surfaceColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(24.dp))
            .pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        accX = 0f
                        accY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        accX += dragAmount.x
                        accY += dragAmount.y
                        val dir = RemoteFormatters.detectSwipeDirection(accX, accY, thresholdPx = 90f)
                        if (dir != null) {
                            onSwipe(dir)
                            accX = 0f
                            accY = 0f
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Icon(Icons.Rounded.TouchApp, null, tint = FmColors.AccentBright, modifier = Modifier.size(34.dp))
            Text(
                text = stringResource(R.string.remote_touch_hint),
                color = FmColors.TextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HardwareKey(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    iconTint: Color = FmColors.TextPrimary,
    surfaceColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        color = surfaceColor,
        shape = RoundedCornerShape(13.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.7f)),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(19.dp))
            Text(label, color = FmColors.TextPrimary, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@Composable
private fun VerticalRocker(
    modifier: Modifier = Modifier,
    surfaceColor: Color,
    borderColor: Color,
    topIcon: ImageVector,
    topDesc: String,
    onTop: () -> Unit,
    centerText: String,
    centerColor: Color,
    onCenter: (() -> Unit)? = null,
    bottomIcon: ImageVector,
    bottomDesc: String,
    onBottom: () -> Unit,
) {
    Surface(
        modifier = modifier,
        color = surfaceColor,
        shape = RoundedCornerShape(24.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.8f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(onClick = onTop),
                contentAlignment = Alignment.Center,
            ) {
                Icon(topIcon, contentDescription = topDesc, tint = FmColors.TextPrimary, modifier = Modifier.size(24.dp))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (onCenter != null) Modifier.clickable(onClick = onCenter) else Modifier)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = centerText,
                    color = centerColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(onClick = onBottom),
                contentAlignment = Alignment.Center,
            ) {
                Icon(bottomIcon, contentDescription = bottomDesc, tint = FmColors.TextPrimary, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun UtilityMatrixKey(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    surfaceColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    val bg = if (active) activeColor.copy(alpha = 0.2f) else surfaceColor
    val brd = if (active) activeColor.copy(alpha = 0.7f) else borderColor.copy(alpha = 0.7f)
    val fg = if (active) activeColor else FmColors.TextPrimary

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, brd),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun TransportIconKey(
    icon: ImageVector,
    desc: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp),
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ProMiniChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean,
    surfaceColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    val bg = if (active) FmColors.AccentSoft else surfaceColor
    val brd = if (active) FmColors.Accent else borderColor.copy(alpha = 0.65f)
    val fg = if (active) FmColors.AccentBright else FmColors.TextPrimary

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .border(1.dp, brd, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(14.dp))
            Text(label, color = fg, fontSize = 9.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun KeyboardSheetContent(
    textInput: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onVoice: () -> Unit,
    onKeyAction: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.remote_keyboard_title),
            style = MaterialTheme.typography.titleMedium,
            color = FmColors.AccentBright,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                modifier = Modifier.weight(1f),
                value = textInput,
                onValueChange = onTextChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.remote_keyboard_hint), color = FmColors.TextMuted) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FmColors.Accent,
                    unfocusedBorderColor = FmColors.Border,
                    focusedTextColor = FmColors.TextPrimary,
                    unfocusedTextColor = FmColors.TextPrimary,
                    focusedContainerColor = FmColors.SurfaceDeep,
                    unfocusedContainerColor = FmColors.SurfaceDeep,
                ),
                shape = RoundedCornerShape(12.dp),
            )
            Button(
                onClick = onSend,
                colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(54.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.remote_keyboard_send))
            }
            IconButton(onClick = onVoice) {
                Icon(Icons.Rounded.Mic, "جستجوی صوتی", tint = FmColors.AccentBright)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { onKeyAction("backspace") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.AutoMirrored.Rounded.Backspace, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("پاک کردن حرف")
            }
            OutlinedButton(
                onClick = {
                    onTextChange("")
                    onKeyAction("clear")
                },
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("خالی کردن")
            }
            OutlinedButton(onClick = { onKeyAction("enter") }, shape = RoundedCornerShape(10.dp)) {
                Text("Enter")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleSheetContent(
    enabled: Boolean,
    externalName: String?,
    delayMs: Long,
    sizeSp: Int,
    color: String,
    background: String,
    onToggle: () -> Unit,
    onUpload: () -> Unit,
    onDelay: (Int) -> Unit,
    onStyle: (Int?, String?, String?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("زیرنویس و ظاهر آن", style = MaterialTheme.typography.titleMedium, color = FmColors.AccentBright)
            FilterChip(
                selected = enabled,
                onClick = onToggle,
                leadingIcon = { Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(16.dp)) },
                label = { Text(if (enabled) "روشن" else "خاموش") },
            )
        }
        Button(
            onClick = onUpload,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = FmColors.SurfaceDeep, contentColor = FmColors.AccentBright),
            shape = RoundedCornerShape(12.dp),
        ) {
            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("آپلود فایل SRT / VTT روی تلویزیون")
        }
        if (!externalName.isNullOrBlank()) {
            Text("زیرنویس فعال: $externalName", style = MaterialTheme.typography.labelSmall, color = FmColors.AccentBright)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("تاخیر: ${RemoteFormatters.formatDelay(delayMs)}", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onDelay(-250) }, shape = RoundedCornerShape(10.dp)) { Text("−۰.۲۵") }
                OutlinedButton(onClick = { onDelay(250) }, shape = RoundedCornerShape(10.dp)) { Text("+۰.۲۵") }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(18 to "کوچک", 22 to "متوسط", 26 to "بزرگ", 30 to "خیلی بزرگ").forEach { (sz, lbl) ->
                FilterChip(
                    selected = sizeSp == sz,
                    onClick = { onStyle(sz, null, null) },
                    label = { Text(lbl) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FmColors.Accent,
                        selectedLabelColor = FmColors.Background,
                    ),
                )
            }
            FilterChip(selected = color == "white", onClick = { onStyle(null, "white", null) }, label = { Text("سفید") })
            FilterChip(selected = color == "amber", onClick = { onStyle(null, "amber", null) }, label = { Text("زرد سینمایی") })
            listOf("none" to "شفاف", "semi" to "نیمه‌شفاف", "solid" to "مشکی").forEach { (bg, lbl) ->
                FilterChip(selected = background == bg, onClick = { onStyle(null, null, bg) }, label = { Text(lbl) })
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun XraySheetContent(
    active: Boolean,
    director: String,
    cast: List<String>,
    overview: String,
    onToggleTvXray: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("X-Ray زنده", style = MaterialTheme.typography.titleMedium, color = FmColors.AccentBright)
        if (!active) {
            Text("فعلاً ویدیویی در حال پخش نیست.", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
        } else {
            if (director.isNotBlank()) {
                Text("کارگردان: $director", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextPrimary)
            }
            if (cast.isNotEmpty()) {
                Text("بازیگران: ${cast.joinToString("، ")}", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
            }
            if (overview.isNotBlank()) {
                Text(overview, style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
            }
            if (director.isBlank() && cast.isEmpty() && overview.isBlank()) {
                Text("اطلاعات تکمیلی در دسترس نیست.", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
            }
            Button(
                onClick = onToggleTvXray,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("نمایش / بستن X-Ray روی تلویزیون")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepSheetContent(
    remainingSec: Int,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = if (remainingSec > 0) {
                stringResource(R.string.player_sleep_active, RemoteFormatters.formatDuration(remainingSec * 1000L))
            } else {
                stringResource(R.string.player_sleep_title)
            },
            style = MaterialTheme.typography.titleMedium,
            color = FmColors.AccentBright,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "خاموش", 15 to "۱۵ دقیقه", 30 to "۳۰ دقیقه", 45 to "۴۵ دقیقه", 60 to "۶۰ دقیقه", 90 to "۹۰ دقیقه").forEach { (min, label) ->
                FilterChip(
                    selected = (min == 0 && remainingSec == 0),
                    onClick = { onSelect(min) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FmColors.Accent,
                        selectedLabelColor = FmColors.Background,
                    ),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
