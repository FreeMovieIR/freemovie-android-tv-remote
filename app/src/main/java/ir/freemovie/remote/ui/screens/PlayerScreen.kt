package ir.freemovie.remote.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ir.freemovie.remote.R
import ir.freemovie.remote.RemoteUiState
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.data.RemoteQueueItemDto
import ir.freemovie.remote.ui.theme.FmColors
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    state: RemoteUiState,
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
    onModifyQueue: (action: String, id: String, item: RemoteQueueItemDto?) -> Unit,
) {
    val context = LocalContext.current
    val np = state.tvState.nowPlaying
    val duration = np.durationMs.coerceAtLeast(1L)
    var draggingSeek by remember { mutableStateOf(false) }
    var dragSeekFraction by remember { mutableFloatStateOf(0f) }
    var showPhoneXray by remember { mutableStateOf(false) }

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

    val currentFraction = if (draggingSeek) {
        dragSeekFraction
    } else {
        (np.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
    val maxVol = state.tvState.maxVolume.coerceAtLeast(1)
    val volPct = ((state.tvState.volume.toFloat() / maxVol.toFloat()) * 100f).coerceIn(0f, 100f)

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Now playing + scrub bar + transport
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
                            send("seek_to", ms = (dragSeekFraction * duration).roundToLong())
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = FmColors.AccentBright,
                            activeTrackColor = FmColors.Accent,
                            inactiveTrackColor = FmColors.Border,
                        ),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(RemoteFormatters.formatDuration((currentFraction * duration).roundToLong()), style = MaterialTheme.typography.labelSmall, color = FmColors.TextPrimary)
                        Text(RemoteFormatters.formatDuration(np.durationMs), style = MaterialTheme.typography.labelSmall, color = FmColors.TextMuted)
                    }
                } else {
                    Text(stringResource(R.string.player_nothing_playing), style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                    Text(stringResource(R.string.player_nothing_hint), style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { send("seek_by", ms = -30_000L) }) {
                        Icon(Icons.Rounded.FastRewind, "-30s", tint = FmColors.TextMuted, modifier = Modifier.size(28.dp))
                    }
                    IconButton(onClick = { send("seek_by", ms = -10_000L) }) {
                        Icon(Icons.Rounded.Replay10, "-10s", tint = FmColors.TextPrimary, modifier = Modifier.size(30.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(FmColors.Accent)
                            .clickable { send("toggle") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (np.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "پخش/توقف",
                            tint = FmColors.Background,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    IconButton(onClick = { send("seek_by", ms = 10_000L) }) {
                        Icon(Icons.Rounded.Forward10, "+10s", tint = FmColors.TextPrimary, modifier = Modifier.size(30.dp))
                    }
                    IconButton(onClick = { send("seek_by", ms = 30_000L) }) {
                        Icon(Icons.Rounded.FastForward, "+30s", tint = FmColors.TextMuted, modifier = Modifier.size(28.dp))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { send("skip_intro") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = FmColors.SurfaceDeep, contentColor = FmColors.AccentBright),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text(stringResource(R.string.player_skip_intro), style = MaterialTheme.typography.labelLarge) }
                    OutlinedButton(onClick = onTogglePrivateListening, shape = RoundedCornerShape(12.dp)) {
                        Icon(
                            Icons.Rounded.Headphones,
                            "حالت هدفون",
                            tint = if (state.privateListeningActive) FmColors.AccentBright else FmColors.TextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    OutlinedButton(onClick = { send("stop") }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.Stop, null, tint = FmColors.Danger, modifier = Modifier.size(18.dp))
                    }
                }

                if (np.hasPrevEpisode || np.hasNextEpisode) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { send("prev_episode") }, enabled = np.hasPrevEpisode, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.player_prev_ep))
                        }
                        OutlinedButton(onClick = { send("next_episode") }, enabled = np.hasNextEpisode, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text(stringResource(R.string.player_next_ep))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.SkipNext, null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Volume card
        Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.player_volume_title), style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                    Text("${volPct.roundToInt()}٪", style = MaterialTheme.typography.labelLarge, color = FmColors.AccentBright)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { send("mute_toggle") }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeOff, null, tint = if (state.tvState.isMuted) FmColors.Danger else FmColors.TextMuted)
                    }
                    FlowRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(20, 40, 60, 80, 100).forEach { pct ->
                            FilterChip(
                                selected = kotlin.math.abs(volPct.roundToInt() - pct) <= 6,
                                onClick = { send("volume_set", i = pct) },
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
                    IconButton(onClick = { send("volume_up") }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = FmColors.AccentBright)
                    }
                }
            }
        }

        // Quality & Audio tracks
        if (np.qualities.isNotEmpty() || np.audioTracks.isNotEmpty()) {
            Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (np.qualities.isNotEmpty()) {
                        Text("کیفیت پخش", style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            np.qualities.forEach { q ->
                                FilterChip(
                                    selected = q.selected,
                                    onClick = { send("quality_select", str = q.url) },
                                    label = { Text(q.quality.ifBlank { "Auto" }) },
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
                    if (np.audioTracks.isNotEmpty()) {
                        Text("ترک صوتی (دوبله / زبان اصلی)", style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            np.audioTracks.forEachIndexed { idx, t ->
                                FilterChip(
                                    selected = t.selected,
                                    onClick = { send("audio_track", i = idx) },
                                    label = { Text(t.label) },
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
            }
        }

        // Subtitles Upload + Delay + Style
        Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("زیرنویس و ظاهر آن", style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                    FilterChip(
                        selected = np.subtitlesEnabled,
                        onClick = { send("subtitle_toggle") },
                        leadingIcon = { Icon(Icons.Rounded.Subtitles, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (np.subtitlesEnabled) "روشن" else "خاموش") },
                    )
                }
                Button(
                    onClick = { subPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = FmColors.SurfaceDeep, contentColor = FmColors.AccentBright),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("آپلود فایل SRT / VTT روی تلویزیون")
                }
                if (!np.externalSubName.isNullOrBlank()) {
                    Text("زیرنویس فعال: ${np.externalSubName}", style = MaterialTheme.typography.labelSmall, color = FmColors.AccentBright)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("تاخیر: ${RemoteFormatters.formatDelay(np.subtitleDelayMs)}", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { send("subtitle_delay", i = -250) }, shape = RoundedCornerShape(10.dp)) { Text("−۰.۲۵") }
                        OutlinedButton(onClick = { send("subtitle_delay", i = 250) }, shape = RoundedCornerShape(10.dp)) { Text("+۰.۲۵") }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(18 to "کوچک", 22 to "متوسط", 26 to "بزرگ", 30 to "خیلی بزرگ").forEach { (sz, lbl) ->
                        FilterChip(
                            selected = np.subStyle.sizeSp == sz,
                            onClick = { send("sub_style", subSize = sz) },
                            label = { Text(lbl) },
                        )
                    }
                    FilterChip(
                        selected = np.subStyle.color == "white",
                        onClick = { send("sub_style", subColor = "white") },
                        label = { Text("سفید") },
                    )
                    FilterChip(
                        selected = np.subStyle.color == "amber",
                        onClick = { send("sub_style", subColor = "amber") },
                        label = { Text("زرد سینمایی") },
                    )
                    listOf("none" to "شفاف", "semi" to "نیمه‌شفاف", "solid" to "مشکی").forEach { (bg, lbl) ->
                        FilterChip(
                            selected = np.subStyle.background == bg,
                            onClick = { send("sub_style", subBg = bg) },
                            label = { Text(lbl) },
                        )
                    }
                }
            }
        }

        // Speed + Tools
        Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.player_speed_title), style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        FilterChip(
                            selected = kotlin.math.abs(np.speed - spd) < 0.05f,
                            onClick = { send("speed", flt = spd) },
                            label = { Text("${spd}x", fontWeight = FontWeight.Medium) },
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = false,
                        onClick = { send("aspect_next") },
                        leadingIcon = { Icon(Icons.Rounded.AspectRatio, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(RemoteFormatters.aspectLabel(np.aspectMode)) },
                    )
                    FilterChip(
                        selected = false,
                        onClick = { send("bookmark_add") },
                        leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(stringResource(R.string.player_bookmark)) },
                    )
                    FilterChip(
                        selected = showPhoneXray,
                        onClick = { showPhoneXray = !showPhoneXray },
                        leadingIcon = { Icon(Icons.Rounded.Info, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("X-Ray روی گوشی") },
                    )
                    FilterChip(
                        selected = false,
                        onClick = { send("xray_toggle") },
                        label = { Text("X-Ray روی TV") },
                    )
                }
            }
        }

        // Live X-Ray card on phone
        if (showPhoneXray && np.active) {
            Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("X-Ray زنده", style = MaterialTheme.typography.titleMedium, color = FmColors.AccentBright)
                    val x = np.xray
                    if (x.director.isNotBlank()) {
                        Text("کارگردان: ${x.director}", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextPrimary)
                    }
                    if (x.cast.isNotEmpty()) {
                        Text("بازیگران: ${x.cast.joinToString("، ")}", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
                    }
                    if (x.overview.isNotBlank()) {
                        Text(x.overview, style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
                    }
                    if (x.director.isBlank() && x.cast.isEmpty() && x.overview.isBlank()) {
                        Text("اطلاعات تکمیلی در دسترس نیست", style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)
                    }
                }
            }
        }

        // Smart Bookmarks
        if (np.bookmarks.isNotEmpty()) {
            Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نشانک‌های این ویدیو", style = MaterialTheme.typography.titleMedium, color = FmColors.AccentBright)
                    np.bookmarks.forEach { bm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FmColors.SurfaceDeep)
                                .clickable { send("bookmark_jump", ms = bm.positionMs) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(bm.label.ifBlank { RemoteFormatters.formatDuration(bm.positionMs) }, color = FmColors.TextPrimary)
                            IconButton(onClick = { send("bookmark_delete", str = bm.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, "حذف", tint = FmColors.TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Up Next Queue
        if (state.tvState.queue.isNotEmpty()) {
            Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.QueueMusic, null, tint = FmColors.AccentBright)
                            Text("صف پخش (${state.tvState.queue.size})", style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onModifyQueue("play_next", "", null) }, shape = RoundedCornerShape(10.dp)) { Text("پخش بعدی") }
                            OutlinedButton(onClick = { onModifyQueue("clear", "", null) }, shape = RoundedCornerShape(10.dp)) { Text("پاک کردن") }
                        }
                    }
                    state.tvState.queue.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(FmColors.SurfaceDeep)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.title, color = FmColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onModifyQueue("remove", item.id, null) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, "حذف", tint = FmColors.TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Sleep Timer
        Surface(modifier = Modifier.fillMaxWidth(), color = FmColors.Surface, shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
