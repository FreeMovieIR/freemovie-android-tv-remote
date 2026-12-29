package ir.freemovie.remote.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import ir.freemovie.remote.R
import ir.freemovie.remote.RemoteUiState
import ir.freemovie.remote.data.RemoteFormatters
import ir.freemovie.remote.ui.theme.FmColors

@Composable
fun ConnectScreen(
    state: RemoteUiState,
    onScan: () -> Unit,
    onPair: (host: String, port: String, pin: String) -> Unit,
    onSwitchTv: (String) -> Unit,
    onRemoveTv: (String) -> Unit,
    onDisconnect: () -> Unit,
    onToggleOled: () -> Unit,
    onToggleHardwareVolume: () -> Unit,
    onDismissUpdates: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
) {
    val context = LocalContext.current
    var host by remember { mutableStateOf(state.connection?.host.orEmpty()) }
    var port by remember { mutableStateOf(state.connection?.port?.toString() ?: "8765") }
    var pin by remember { mutableStateOf("") }
    var qrError by remember { mutableStateOf<String?>(null) }
    val qrInvalidText = stringResource(R.string.connect_qr_invalid)

    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents ?: return@rememberLauncherForActivityResult
        val parsed = RemoteFormatters.parsePairUri(raw)
        if (parsed != null) {
            qrError = null
            host = parsed.host
            port = parsed.port.toString()
            pin = parsed.pin
            onPair(parsed.host, parsed.port.toString(), parsed.pin)
        } else {
            qrError = qrInvalidText
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(R.string.connect_title), style = MaterialTheme.typography.headlineSmall, color = FmColors.TextPrimary)
        Text(stringResource(R.string.connect_subtitle), style = MaterialTheme.typography.bodyMedium, color = FmColors.TextMuted)

        // Weekly non-intrusive update banners from GitHub Releases
        listOfNotNull(state.remoteUpdate, state.tvUpdate).forEach { upd ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = FmColors.AccentSoft,
                shape = RoundedCornerShape(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val appLabel = if (upd.repoName.contains("remote")) "ریموت گوشی" else "فیری مووی تی‌وی"
                        Text("نسخه جدید $appLabel آماده است", style = MaterialTheme.typography.labelLarge, color = FmColors.AccentBright)
                        Text("${upd.tagName} · بررسی هفتگی از گیت‌هاب", style = MaterialTheme.typography.labelSmall, color = FmColors.TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismissUpdates) {
                            Text("بعداً", color = FmColors.TextMuted)
                        }
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upd.downloadUrl)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("دانلود")
                        }
                    }
                }
            }
        }

        // Manual check row (respects weekly quiet cadence automatically)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "بررسی هفتگی نسخه جدید (ریموت و TV)",
                style = MaterialTheme.typography.labelSmall,
                color = FmColors.TextMuted,
            )
            TextButton(
                onClick = { if (!state.checkingUpdates) onCheckUpdates() },
                enabled = !state.checkingUpdates,
            ) {
                Text(if (state.checkingUpdates) "در حال بررسی…" else "بررسی نسخه جدید", color = FmColors.AccentBright)
            }
        }

        // QR scanner primary action
        Button(
            onClick = {
                qrError = null
                val options = ScanOptions().apply {
                    setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                    setPrompt("دوربین را روبه‌روی QR کد تلویزیون بگیرید")
                    setBeepEnabled(false)
                    setOrientationLocked(false)
                }
                qrLauncher.launch(options)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(Icons.Rounded.QrCodeScanner, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.connect_scan_qr))
        }
        if (!qrError.isNullOrBlank()) {
            Text(qrError.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = FmColors.Danger)
        }

        // Multi-TV saved list
        if (state.savedConnections.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = FmColors.Surface,
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("تلویزیون‌های ذخیره‌شده", style = MaterialTheme.typography.titleMedium, color = FmColors.AccentBright)
                    state.savedConnections.forEach { saved ->
                        val isActive = state.connection?.key == saved.key
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSwitchTv(saved.key) },
                            color = if (isActive) FmColors.AccentSoft else FmColors.SurfaceDeep,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Tv, null, tint = if (isActive) FmColors.AccentBright else FmColors.TextMuted)
                                    Column {
                                        Text(saved.tvName, style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                                        Text("${saved.host}:${saved.port}", style = MaterialTheme.typography.labelSmall, color = FmColors.TextMuted)
                                    }
                                }
                                IconButton(onClick = { onRemoveTv(saved.key) }) {
                                    Icon(Icons.Rounded.Delete, "حذف", tint = FmColors.TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (state.connection != null) {
                        OutlinedButton(onClick = onDisconnect, shape = RoundedCornerShape(12.dp)) {
                            Text(stringResource(R.string.connect_disconnect), color = FmColors.Danger)
                        }
                    }
                }
            }
        }

        // App Preferences (OLED + Hardware Volume)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("تنظیمات ریموت", style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("حالت تاریک واقعی (OLED)", style = MaterialTheme.typography.bodyLarge, color = FmColors.TextPrimary)
                        Text("پس‌زمینه مشکی مطلق برای مصرف کمتر باتری", style = MaterialTheme.typography.labelSmall, color = FmColors.TextMuted)
                    }
                    Switch(
                        checked = state.oledMode,
                        onCheckedChange = { onToggleOled() },
                        colors = SwitchDefaults.colors(checkedTrackColor = FmColors.Accent),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("کنترل صدا با دکمه‌های گوشی", style = MaterialTheme.typography.bodyLarge, color = FmColors.TextPrimary)
                        Text("دکمه ولوم گوشی صدای تلویزیون را کم/زیاد می‌کند", style = MaterialTheme.typography.labelSmall, color = FmColors.TextMuted)
                    }
                    Switch(
                        checked = state.hardwareVolumeEnabled,
                        onCheckedChange = { onToggleHardwareVolume() },
                        colors = SwitchDefaults.colors(checkedTrackColor = FmColors.Accent),
                    )
                }
            }
        }

        // Auto-discovery
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.connect_discovered), style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                    OutlinedButton(onClick = onScan, shape = RoundedCornerShape(10.dp)) {
                        if (state.scanning) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = FmColors.Accent)
                        } else {
                            Icon(Icons.Rounded.Radar, null, modifier = Modifier.size(18.dp), tint = FmColors.AccentBright)
                        }
                    }
                }
                if (state.discoveredTvs.isEmpty()) {
                    Text(
                        text = if (state.scanning) stringResource(R.string.connect_scanning) else stringResource(R.string.connect_help),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FmColors.TextMuted,
                    )
                } else {
                    state.discoveredTvs.forEach { tv ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    host = tv.host
                                    port = tv.port.toString()
                                },
                            color = FmColors.SurfaceDeep,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Tv, null, tint = FmColors.AccentBright)
                                Column {
                                    Text(tv.name, style = MaterialTheme.typography.titleMedium, color = FmColors.TextPrimary)
                                    Text("${tv.host}:${tv.port}", style = MaterialTheme.typography.labelSmall, color = FmColors.TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manual IP + PIN
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = FmColors.Surface,
            shape = RoundedCornerShape(16.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.connect_manual), style = MaterialTheme.typography.titleMedium, color = FmColors.AccentBright)
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = host,
                    onValueChange = { host = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.connect_ip_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FmColors.Accent,
                        unfocusedBorderColor = FmColors.Border,
                        focusedTextColor = FmColors.TextPrimary,
                        unfocusedTextColor = FmColors.TextPrimary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        modifier = Modifier.weight(0.42f),
                        value = port,
                        onValueChange = { port = it.filter(Char::isDigit).take(5) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.connect_port_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FmColors.Accent,
                            unfocusedBorderColor = FmColors.Border,
                            focusedTextColor = FmColors.TextPrimary,
                            unfocusedTextColor = FmColors.TextPrimary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                        modifier = Modifier.weight(0.58f),
                        value = pin,
                        onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.connect_pin_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FmColors.Accent,
                            unfocusedBorderColor = FmColors.Border,
                            focusedTextColor = FmColors.TextPrimary,
                            unfocusedTextColor = FmColors.TextPrimary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    )
                }

                if (!state.connectError.isNullOrBlank()) {
                    Text(state.connectError, style = MaterialTheme.typography.bodyMedium, color = FmColors.Danger)
                }

                Button(
                    onClick = { onPair(host, port, pin) },
                    enabled = !state.pairingBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent, contentColor = FmColors.Background),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (state.pairingBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = FmColors.Background)
                    } else {
                        Text(stringResource(R.string.connect_pair_btn))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
