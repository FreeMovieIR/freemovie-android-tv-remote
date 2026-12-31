package ir.freemovie.remote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.freemovie.remote.RemoteUiState
import ir.freemovie.remote.data.AtvProto
import ir.freemovie.remote.data.AtvRemoteStatus
import ir.freemovie.remote.data.ControllableTvApp
import ir.freemovie.remote.ui.theme.FmColors

@Composable
fun AppsRemoteScreen(
    state: RemoteUiState,
    onRefreshApps: () -> Unit,
    onLaunchApp: (ControllableTvApp) -> Unit,
    onLaunchDeepLink: (String) -> Unit,
    onStartPairing: (String) -> Unit,
    onSubmitPin: (String) -> Unit,
    onCancelPairing: () -> Unit,
    onConnectSystem: () -> Unit,
    onForgetSystem: () -> Unit,
    onSendKey: (Int) -> Unit,
    onSendText: (String) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val atv = state.atvState
    val cardBg = if (state.oledMode) Color(0xFF0E0E0E) else FmColors.Surface
    val installedApps = state.tvApps

    var pinInput by remember { mutableStateOf("") }
    var hostInput by remember(state.connection?.host, atv.host) {
        mutableStateOf(atv.host.ifBlank { state.connection?.host.orEmpty() })
    }
    var searchText by remember { mutableStateOf("") }
    var linkInput by remember { mutableStateOf("") }

    fun pressKey(keyCode: Int) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSendKey(keyCode)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. System Remote (Android TV Remote v2) Status & Pairing Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (atv.status == AtvRemoteStatus.CONNECTED) FmColors.Success.copy(alpha = 0.45f)
                    else FmColors.Border,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val dotColor = when (atv.status) {
                            AtvRemoteStatus.CONNECTED -> FmColors.Success
                            AtvRemoteStatus.CONNECTING, AtvRemoteStatus.WAITING_PIN -> FmColors.Accent
                            AtvRemoteStatus.ERROR -> FmColors.Danger
                            AtvRemoteStatus.DISCONNECTED -> FmColors.TextMuted
                        }
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "کنترل همه اپ‌های تلویزیون",
                                style = MaterialTheme.typography.titleSmall,
                                color = FmColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = when (atv.status) {
                                    AtvRemoteStatus.CONNECTED -> "متصل به سیستم تلویزیون (آپارات، فیلیمو، نماوا، یوتیوب...)"
                                    AtvRemoteStatus.CONNECTING -> "در حال اتصال به سرویس ریموت تلویزیون…"
                                    AtvRemoteStatus.WAITING_PIN -> "کد ۶ کاراکتری نمایش‌داده‌شده روی تلویزیون را وارد کنید"
                                    AtvRemoteStatus.ERROR -> atv.error.ifBlank { "خطا در اتصال به ریموت سیستم" }
                                    AtvRemoteStatus.DISCONNECTED -> "یک‌بار با کد روی تلویزیون جفت‌سازی کنید"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (atv.status == AtvRemoteStatus.ERROR) FmColors.Danger else FmColors.TextMuted,
                                maxLines = 2,
                            )
                        }
                        if (atv.status == AtvRemoteStatus.CONNECTED) {
                            TextButton(onClick = onForgetSystem) {
                                Text("لغو", color = FmColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                    }

                    when (atv.status) {
                        AtvRemoteStatus.WAITING_PIN -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = pinInput,
                                    onValueChange = { if (it.length <= 6) pinInput = it.uppercase() },
                                    singleLine = true,
                                    placeholder = { Text("مثلاً A1B2C3") },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FmColors.Accent,
                                        unfocusedBorderColor = FmColors.Border,
                                        focusedTextColor = FmColors.TextPrimary,
                                        unfocusedTextColor = FmColors.TextPrimary,
                                    ),
                                )
                                Button(
                                    onClick = { onSubmitPin(pinInput) },
                                    enabled = pinInput.length == 6,
                                    colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent),
                                ) {
                                    Text("تایید", color = FmColors.Background)
                                }
                            }
                            TextButton(onClick = onCancelPairing) {
                                Text("انصراف", color = FmColors.TextMuted)
                            }
                        }
                        AtvRemoteStatus.CONNECTED -> Unit
                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = hostInput,
                                    onValueChange = { hostInput = it },
                                    singleLine = true,
                                    placeholder = { Text("IP تلویزیون") },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FmColors.Accent,
                                        unfocusedBorderColor = FmColors.Border,
                                        focusedTextColor = FmColors.TextPrimary,
                                        unfocusedTextColor = FmColors.TextPrimary,
                                    ),
                                )
                                if (atv.isPaired) {
                                    Button(
                                        onClick = onConnectSystem,
                                        colors = ButtonDefaults.buttonColors(containerColor = FmColors.Accent),
                                    ) {
                                        Text("اتصال", color = FmColors.Background)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onStartPairing(hostInput) },
                                ) {
                                    Text(if (atv.isPaired) "جفت مجدد" else "جفت‌سازی", color = FmColors.AccentBright)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Installed Media Apps Quick Launcher Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = FmColors.Accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "اپ‌های نصب‌شده روی تلویزیون (${installedApps.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = FmColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onRefreshApps, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "به‌روزرسانی", tint = FmColors.TextMuted, modifier = Modifier.size(18.dp))
                    }
                }

                if (installedApps.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, FmColors.Border),
                    ) {
                        Text(
                            text = if (state.loadingApps) {
                                "در حال دریافت لیست اپ‌های نصب‌شده روی تلویزیون…"
                            } else if (state.connection == null) {
                                "برای نمایش فقط اپ‌های نصب‌شده، ابتدا از تب «اتصال» به فیری‌مووی تی‌وی وصل شوید."
                            } else {
                                "هنوز اپی دریافت نشد — روی دکمه به‌روزرسانی بزنید."
                            },
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = FmColors.TextMuted,
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(installedApps, key = { it.packageName }) { app ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onLaunchApp(app) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (app.packageName == "com.sabaidea.aparat.tv") {
                                    FmColors.Accent.copy(alpha = 0.16f)
                                } else {
                                    cardBg
                                },
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (app.packageName == "com.sabaidea.aparat.tv") FmColors.Accent.copy(alpha = 0.55f)
                                    else FmColors.Border,
                                ),
                            ) {
                                Text(
                                    text = app.label,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    color = FmColors.TextPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. System D-Pad & Navigation
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, FmColors.Border),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Top action bar: Back, Home, Menu, Power
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RoundAction(Icons.AutoMirrored.Rounded.ArrowBack, "بازگشت") { pressKey(AtvProto.KEYCODE_BACK) }
                        RoundAction(Icons.Rounded.Home, "خانه") { pressKey(AtvProto.KEYCODE_HOME) }
                        RoundAction(Icons.Rounded.Menu, "منو") { pressKey(AtvProto.KEYCODE_MENU) }
                        RoundAction(Icons.Rounded.PowerSettingsNew, "پاور", tint = FmColors.Danger) { pressKey(AtvProto.KEYCODE_POWER) }
                    }

                    // D-Pad ring
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DpadButton(Icons.Rounded.KeyboardArrowUp, "بالا") { pressKey(AtvProto.KEYCODE_DPAD_UP) }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DpadButton(Icons.Rounded.KeyboardArrowRight, "راست") { pressKey(AtvProto.KEYCODE_DPAD_RIGHT) }
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(FmColors.Accent)
                                    .clickable { pressKey(AtvProto.KEYCODE_DPAD_CENTER) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("OK", color = FmColors.Background, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            }
                            DpadButton(Icons.Rounded.KeyboardArrowLeft, "چپ") { pressKey(AtvProto.KEYCODE_DPAD_LEFT) }
                        }
                        DpadButton(Icons.Rounded.KeyboardArrowDown, "پایین") { pressKey(AtvProto.KEYCODE_DPAD_DOWN) }
                    }

                    // Media transport bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RoundAction(Icons.Rounded.SkipPrevious, "قبلی") { pressKey(AtvProto.KEYCODE_MEDIA_PREVIOUS) }
                        RoundAction(Icons.Rounded.FastRewind, "عقب") { pressKey(AtvProto.KEYCODE_MEDIA_REWIND) }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(FmColors.Accent.copy(alpha = 0.2f))
                                .border(1.dp, FmColors.Accent, CircleShape)
                                .clickable { pressKey(AtvProto.KEYCODE_MEDIA_PLAY_PAUSE) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "پخش/مکث", tint = FmColors.AccentBright, modifier = Modifier.size(30.dp))
                        }
                        RoundAction(Icons.Rounded.FastForward, "جلو") { pressKey(AtvProto.KEYCODE_MEDIA_FAST_FORWARD) }
                        RoundAction(Icons.Rounded.SkipNext, "بعدی") { pressKey(AtvProto.KEYCODE_MEDIA_NEXT) }
                    }

                    // Volume bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RoundAction(Icons.AutoMirrored.Rounded.VolumeDown, "کم") { pressKey(AtvProto.KEYCODE_VOLUME_DOWN) }
                        RoundAction(Icons.AutoMirrored.Rounded.VolumeMute, "بی‌صدا") { pressKey(AtvProto.KEYCODE_VOLUME_MUTE) }
                        RoundAction(Icons.AutoMirrored.Rounded.VolumeUp, "زیاد") { pressKey(AtvProto.KEYCODE_VOLUME_UP) }
                    }
                }
            }
        }

        // 4. Text / Search Sender + Deep-Link Launcher (Aparat / YouTube URLs)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, FmColors.Border),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "تایپ در جستجوی اپ / ارسال لینک ویدیو",
                        style = MaterialTheme.typography.titleSmall,
                        color = FmColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            singleLine = true,
                            placeholder = { Text("متن برای ارسال به فیلد فعال تلویزیون") },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FmColors.Accent,
                                unfocusedBorderColor = FmColors.Border,
                                focusedTextColor = FmColors.TextPrimary,
                                unfocusedTextColor = FmColors.TextPrimary,
                            ),
                        )
                        IconButton(
                            onClick = {
                                onSendText(searchText)
                                searchText = ""
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FmColors.Accent),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "ارسال متن", tint = FmColors.Background)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = linkInput,
                            onValueChange = { linkInput = it },
                            singleLine = true,
                            placeholder = { Text("لینک آپارات یا یوتیوب (aparat.com/v/...)") },
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FmColors.Accent,
                                unfocusedBorderColor = FmColors.Border,
                                focusedTextColor = FmColors.TextPrimary,
                                unfocusedTextColor = FmColors.TextPrimary,
                            ),
                        )
                        IconButton(
                            onClick = {
                                onLaunchDeepLink(linkInput)
                                linkInput = ""
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FmColors.SurfaceDeep),
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = "باز کردن لینک", tint = FmColors.AccentBright)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun DpadButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(FmColors.SurfaceDeep)
            .border(1.dp, FmColors.Border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = FmColors.TextPrimary, modifier = Modifier.size(30.dp))
    }
}

@Composable
private fun RoundAction(
    icon: ImageVector,
    label: String,
    tint: Color = FmColors.TextPrimary,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(FmColors.SurfaceDeep),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = FmColors.TextMuted, maxLines = 1)
    }
}
