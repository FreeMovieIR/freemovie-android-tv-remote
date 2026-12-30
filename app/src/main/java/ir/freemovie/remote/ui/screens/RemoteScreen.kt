package ir.freemovie.remote.ui.screens

import android.app.Activity
import android.content.Intent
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import ir.freemovie.remote.R
import ir.freemovie.remote.RemoteUiState
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.ui.theme.FmColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemoteScreen(
    state: RemoteUiState,
    onDpad: (String) -> Unit,
    onNavigateTv: (String) -> Unit,
    onSendText: (String) -> Unit,
    onKeyAction: (String) -> Unit,
    onPlayback: (String) -> Unit,
    onSwitchToAdvanced: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    var touchpadMode by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                textInput = spoken
                onSendText(spoken)
            }
        }
    }

    fun tapKey(key: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onDpad(key)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Compact live now-playing strip (only visible when playing)
        val np = state.tvState.nowPlaying
        if (np.active) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = FmColors.Surface,
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (np.isPlaying) FmColors.Success else FmColors.Accent),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = np.title.ifBlank { "در حال پخش" },
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = FmColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${RemoteFormatters.formatDuration(np.positionMs)} / ${RemoteFormatters.formatDuration(np.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = FmColors.TextMuted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(FmColors.Accent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPlayback("toggle")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (np.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "پخش یا مکث",
                            tint = FmColors.Background,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        // Mode switch (D-Pad vs Touchpad) + quick switch to Advanced
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = !touchpadMode,
                    onClick = { touchpadMode = false },
                    label = { Text(stringResource(R.string.remote_mode_dpad)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FmColors.Accent,
                        selectedLabelColor = FmColors.Background,
                        containerColor = FmColors.Surface,
                        labelColor = FmColors.TextPrimary,
                    ),
                )
                FilterChip(
                    selected = touchpadMode,
                    onClick = { touchpadMode = true },
                    label = { Text(stringResource(R.string.remote_mode_touch)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FmColors.Accent,
                        selectedLabelColor = FmColors.Background,
                        containerColor = FmColors.Surface,
                        labelColor = FmColors.TextPrimary,
                    ),
                )
                FilterChip(
                    selected = false,
                    onClick = onSwitchToAdvanced,
                    leadingIcon = { Icon(Icons.Rounded.Tune, null, tint = FmColors.AccentBright, modifier = Modifier.size(16.dp)) },
                    label = { Text(stringResource(R.string.remote_layout_advanced)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = FmColors.SurfaceDeep,
                        labelColor = FmColors.AccentBright,
                    ),
                )
            }
        }

        // D-Pad or Touchpad
        if (!touchpadMode) {
            CircularDpad(onKey = ::tapKey)
        } else {
            TouchpadSurface(
                onSwipe = { dir -> tapKey(dir) },
                onTap = { tapKey("ok") },
            )
        }

        // Primary system buttons (Back / Home / Menu)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RemoteActionTile(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.remote_back),
                icon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = FmColors.TextPrimary) },
                onClick = { tapKey("back") },
            )
            RemoteActionTile(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.remote_home),
                icon = { Icon(Icons.Rounded.Home, null, tint = FmColors.AccentBright) },
                onClick = { tapKey("home") },
            )
            RemoteActionTile(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.remote_menu),
                icon = { Icon(Icons.Rounded.Menu, null, tint = FmColors.TextPrimary) },
                onClick = { tapKey("menu") },
            )
        }

        // Quick volume strip with live percentage readout
        val maxVol = state.tvState.maxVolume.coerceAtLeast(1)
        val volPct = ((state.tvState.volume.toFloat() / maxVol.toFloat()) * 100f).coerceIn(0f, 100f).roundToInt()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.remote_volume),
                        style = MaterialTheme.typography.titleMedium,
                        color = FmColors.TextPrimary,
                    )
                    Text(
                        text = if (state.tvState.isMuted) "بی‌صدا" else "$volPct٪",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = if (state.tvState.isMuted) FmColors.Danger else FmColors.AccentBright,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayback("volume_down")
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeDown, null, tint = FmColors.TextPrimary)
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayback("mute_toggle")
                    }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeOff,
                            null,
                            tint = if (state.tvState.isMuted) FmColors.Danger else FmColors.TextMuted,
                        )
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayback("volume_up")
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = FmColors.AccentBright)
                    }
                }
            }
        }

        // Direct text input to TV search
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        onValueChange = { textInput = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.remote_keyboard_hint), color = FmColors.TextMuted) },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (textInput.isNotBlank()) {
                                    onSendText(textInput)
                                    textInput = ""
                                }
                            },
                        ),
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
                        onClick = {
                            if (textInput.isNotBlank()) {
                                onSendText(textInput)
                                textInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.remote_keyboard_send))
                    }
                    IconButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "نام فیلم یا سریال را بگویید")
                                }
                                voiceLauncher.launch(intent)
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Mic, "جستجوی صوتی", tint = FmColors.AccentBright)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onKeyAction("backspace") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("پاک کردن حرف")
                    }
                    OutlinedButton(
                        onClick = {
                            textInput = ""
                            onKeyAction("clear")
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("خالی کردن")
                    }
                    OutlinedButton(
                        onClick = { onKeyAction("enter") },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Enter")
                    }
                }
            }
        }

        // Quick TV Shortcuts
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.remote_shortcuts),
                    style = MaterialTheme.typography.titleMedium,
                    color = FmColors.TextPrimary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val shortcuts = listOf(
                        "search" to R.string.remote_shortcut_search,
                        "library" to R.string.remote_shortcut_library,
                        "downloads" to R.string.remote_shortcut_downloads,
                        "roulette" to R.string.remote_shortcut_roulette,
                        "passport" to R.string.remote_shortcut_passport,
                        "settings" to R.string.remote_shortcut_settings,
                    )
                    shortcuts.forEach { (route, labelRes) ->
                        val active = state.tvState.route == route
                        FilterChip(
                            selected = active,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigateTv(route)
                            },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FmColors.AccentSoft,
                                selectedLabelColor = FmColors.AccentBright,
                                containerColor = FmColors.SurfaceDeep,
                                labelColor = FmColors.TextPrimary,
                            ),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CircularDpad(onKey: (String) -> Unit) {
    Box(
        modifier = Modifier
            .size(236.dp)
            .clip(CircleShape)
            .background(FmColors.Surface)
            .border(1.5.dp, FmColors.Border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = { onKey("up") },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
                .size(64.dp),
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, "بالا", tint = FmColors.TextPrimary, modifier = Modifier.size(38.dp))
        }
        IconButton(
            onClick = { onKey("down") },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(64.dp),
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, "پایین", tint = FmColors.TextPrimary, modifier = Modifier.size(38.dp))
        }
        IconButton(
            onClick = { onKey("right") },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .size(64.dp),
        ) {
            Icon(Icons.Rounded.KeyboardArrowRight, "راست", tint = FmColors.TextPrimary, modifier = Modifier.size(38.dp))
        }
        IconButton(
            onClick = { onKey("left") },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(64.dp),
        ) {
            Icon(Icons.Rounded.KeyboardArrowLeft, "چپ", tint = FmColors.TextPrimary, modifier = Modifier.size(38.dp))
        }
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(FmColors.Accent)
                .clickable { onKey("ok") },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "OK",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = FmColors.Background,
            )
        }
    }
}

@Composable
private fun TouchpadSurface(
    onSwipe: (String) -> Unit,
    onTap: () -> Unit,
) {
    var accX by remember { mutableFloatStateOf(0f) }
    var accY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(FmColors.Surface)
            .border(1.5.dp, FmColors.Border, RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        accX = 0f
                        accY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        accX += dragAmount.x
                        accY += dragAmount.y
                        val dir = RemoteFormatters.detectSwipeDirection(accX, accY, thresholdPx = 95f)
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Icon(Icons.Rounded.TouchApp, null, tint = FmColors.AccentBright, modifier = Modifier.size(38.dp))
            Text(
                text = stringResource(R.string.remote_touch_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = FmColors.TextMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RemoteActionTile(
    modifier: Modifier = Modifier,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        color = FmColors.Surface,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            icon()
            Text(label, style = MaterialTheme.typography.labelSmall, color = FmColors.TextPrimary)
        }
    }
}
