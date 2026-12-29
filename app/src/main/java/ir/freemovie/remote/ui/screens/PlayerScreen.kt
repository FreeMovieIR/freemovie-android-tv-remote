package ir.freemovie.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.freemovie.remote.R
import ir.freemovie.remote.RemoteUiState
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.ui.theme.FmColors
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    state: RemoteUiState,
    onPlayback: (action: String, valueMs: Long?, valueFloat: Float?, valueInt: Int?) -> Unit,
    onSleepTimer: (Int) -> Unit,
) {
    val np = state.tvState.nowPlaying
    val duration = np.durationMs.coerceAtLeast(1L)
    var draggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }

    val currentFraction = if (draggingSeek) {
        dragSeekFraction
    } else {
        (np.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }

    val maxVol = state.tvState.maxVolume.coerceAtLeast(1)
    val volPct = ((state.tvState.volume.toFloat() / maxVol.toFloat()) * 100f).coerceIn(0f, 100f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Now playing card + scrub bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (np.active) {
                    Text(
                        text = np.title.ifBlank { "در حال پخش" },
                        style = MaterialTheme.typography.titleLarge,
                        color = FmColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (np.season != null && np.episode != null) {
                        Text(
                            text = "فصل ${np.season} · قسمت ${np.episode}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FmColors.AccentBright,
                        )
                    }
                    Slider(
                        value = currentFraction,
                        onValueChange = {
                            draggingSeek = true
                            dragSeekFraction = it
                        },
                        onValueChangeFinished = {
                            draggingSeek = false
                            val target = (dragSeekFraction * duration).roundToLong()
                            onPlayback("seek_to", target, null, null)
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = FmColors.AccentBright,
                            activeTrackColor = FmColors.Accent,
                            inactiveTrackColor = FmColors.Border,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = RemoteFormatters.formatDuration((currentFraction * duration).roundToLong()),
                            style = MaterialTheme.typography.labelSmall,
                            color = FmColors.TextPrimary,
                        )
                        Text(
                            text = RemoteFormatters.formatDuration(np.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = FmColors.TextMuted,
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.player_nothing_playing),
                        style = MaterialTheme.typography.titleMedium,
                        color = FmColors.TextPrimary,
                    )
                    Text(
                        text = stringResource(R.string.player_nothing_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FmColors.TextMuted,
                    )
                }

                // Transport buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onPlayback("seek_by", -30_000L, null, null) }) {
                        Icon(Icons.Rounded.FastRewind, "-30s", tint = FmColors.TextMuted, modifier = Modifier.size(28.dp))
                    }
                    IconButton(onClick = { onPlayback("seek_by", -10_000L, null, null) }) {
                        Icon(Icons.Rounded.Replay10, "-10s", tint = FmColors.TextPrimary, modifier = Modifier.size(30.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(FmColors.Accent)
                            .clickable { onPlayback("toggle", null, null, null) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (np.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "پخش/توقف",
                            tint = FmColors.Background,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    IconButton(onClick = { onPlayback("seek_by", 10_000L, null, null) }) {
                        Icon(Icons.Rounded.Forward10, "+10s", tint = FmColors.TextPrimary, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { onPlayback("seek_by", 30_000L, null, null) }) {
                        Icon(Icons.Rounded.FastForward, "+30s", tint = FmColors.TextMuted, modifier = Modifier.size(28.dp))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onPlayback("skip_intro", null, null, null) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FmColors.SurfaceDeep,
                            contentColor = FmColors.AccentBright,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(stringResource(R.string.player_skip_intro), style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { onPlayback("stop", null, null, null) },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Stop, null, tint = FmColors.Danger, modifier = Modifier.size(18.dp))
                    }
                }

                if (np.hasPrevEpisode || np.hasNextEpisode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onPlayback("prev_episode", null, null, null) },
                            enabled = np.hasPrevEpisode,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.player_prev_ep))
                        }
                        OutlinedButton(
                            onClick = { onPlayback("next_episode", null, null, null) },
                            enabled = np.hasNextEpisode,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(stringResource(R.string.player_next_ep))
                            Spacer(Modifier.size(4.dp))
                            Icon(Icons.Rounded.SkipNext, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Volume card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.player_volume_title), style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                    Text("${volPct.roundToInt()}٪", style = MaterialTheme.typography.labelLarge, color = FmColors.AccentBright)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { onPlayback("mute_toggle", null, null, null) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.VolumeOff,
                            null,
                            tint = if (state.tvState.isMuted) FmColors.Danger else FmColors.TextMuted,
                        )
                    }
                    Slider(
                        modifier = Modifier.weight(1f),
                        value = volPct,
                        onValueChange = { },
                        onValueChangeFinished = { },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = FmColors.AccentBright,
                            activeTrackColor = FmColors.Accent,
                            inactiveTrackColor = FmColors.Border,
                        ),
                    )
                    IconButton(onClick = { onPlayback("volume_up", null, null, null) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = FmColors.AccentBright)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(20, 40, 60, 80, 100).forEach { pct ->
                        FilterChip(
                            selected = kotlin.math.abs(volPct.roundToInt() - pct) <= 6,
                            onClick = { onPlayback("volume_set", null, null, pct) },
                            label = { Text("$pct٪") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FmColors.Accent,
                                selectedLabelColor = FmColors.Background,
                                containerColor = FmColors.SurfaceDeep,
                                labelColor = FmColors.TextPrimary,
                            ),
                        )
                    }
                }
            }
        }

        // Speed selector
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.player_speed_title), style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        val selected = kotlin.math.abs(np.speed - spd) < 0.05f
                        FilterChip(
                            selected = selected,
                            onClick = { onPlayback("speed", null, spd, null) },
                            label = { Text("${spd}x", fontWeight = FontWeight.Medium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FmColors.Accent,
                                selectedLabelColor = FmColors.Background,
                                containerColor = FmColors.SurfaceDeep,
                                labelColor = FmColors.TextPrimary,
                            ),
                        )
                    }
                }
            }
        }

        // Useful tools card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.player_tools_title), style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = np.subtitlesEnabled,
                        onClick = { onPlayback("subtitle_toggle", null, null, null) },
                        leadingIcon = { Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.player_sub_toggle)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FmColors.AccentSoft,
                            selectedLabelColor = FmColors.AccentBright,
                            containerColor = FmColors.SurfaceDeep,
                            labelColor = FmColors.TextPrimary,
                        ),
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onPlayback("aspect_next", null, null, null) },
                        leadingIcon = { Icon(Icons.Rounded.AspectRatio, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(RemoteFormatters.aspectLabel(np.aspectMode)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = FmColors.SurfaceDeep,
                            labelColor = FmColors.TextPrimary,
                        ),
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onPlayback("bookmark_add", null, null, null) },
                        leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.player_bookmark)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = FmColors.SurfaceDeep,
                            labelColor = FmColors.TextPrimary,
                        ),
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onPlayback("xray_toggle", null, null, null) },
                        leadingIcon = { Icon(Icons.Rounded.Info, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.player_xray)) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = FmColors.SurfaceDeep,
                            labelColor = FmColors.TextPrimary,
                        ),
                    )
                }

                // Subtitle delay fine-tune
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${stringResource(R.string.player_sub_delay)}: ${RemoteFormatters.formatDelay(np.subtitleDelayMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FmColors.TextMuted,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onPlayback("subtitle_delay", null, null, -250) }, shape = RoundedCornerShape(10.dp)) {
                            Text("−۰.۲۵")
                        }
                        OutlinedButton(onClick = { onPlayback("subtitle_delay", null, null, 250) }, shape = RoundedCornerShape(10.dp)) {
                            Text("+۰.۲۵")
                        }
                    }
                }
            }
        }

        // Sleep timer card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (state.sleepRemainingSec > 0) {
                        stringResource(R.string.player_sleep_active, RemoteFormatters.formatDuration(state.sleepRemainingSec * 1000L))
                    } else {
                        stringResource(R.string.player_sleep_title)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.sleepRemainingSec > 0) FmColors.AccentBright else FmColors.TextPrimary,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "خاموش", 15 to "۱۵ دقیقه", 30 to "۳۰ دقیقه", 60 to "۶۰ دقیقه").forEach { (min, label) ->
                        FilterChip(
                            selected = (min == 0 && state.sleepRemainingSec == 0),
                            onClick = { onSleepTimer(min) },
                            label = { Text(label) },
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
