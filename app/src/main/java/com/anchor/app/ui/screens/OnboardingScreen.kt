package com.anchor.app.ui.screens

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.anchor.app.data.local.AnchorSettings
import com.anchor.app.service.AnchorDeviceAdminReceiver
import com.anchor.app.service.UsageStatsHelper
import com.anchor.app.ui.components.AnchorCard
import com.anchor.app.ui.components.AppPickerDialog
import com.anchor.app.ui.components.BreathingGlowOrb
import com.anchor.app.ui.theme.AnchorColors

@Composable
fun OnboardingScreen(
    initialSettings: AnchorSettings,
    onFinish: (userName: String, sosWhitelist: Set<String>) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var step by remember { mutableIntStateOf(0) }
    var userName by remember { mutableStateOf(initialSettings.userName.takeIf { it != "Kawan" }.orEmpty()) }
    var sosWhitelist by remember { mutableStateOf(initialSettings.sosWhitelist) }
    var showPicker by remember { mutableStateOf(false) }

    var accEnabled by remember { mutableStateOf(UsageStatsHelper.isAccessibilityEnabled(context)) }
    var adminEnabled by remember { mutableStateOf(UsageStatsHelper.isDeviceAdminActive(context)) }
    var batteryIgnored by remember { mutableStateOf(UsageStatsHelper.isIgnoringBatteryOptimizations(context)) }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                UsageStatsHelper.hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            else true
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }

    // Re-check permissions every time user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accEnabled = UsageStatsHelper.isAccessibilityEnabled(context)
                adminEnabled = UsageStatsHelper.isDeviceAdminActive(context)
                batteryIgnored = UsageStatsHelper.isIgnoringBatteryOptimizations(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifGranted = UsageStatsHelper.hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AnchorColors.Bg, AnchorColors.BgBottom)))
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: step indicator + skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { idx ->
                        val active = idx == step
                        val width by animateDpAsState(if (active) 28.dp else 8.dp, spring(dampingRatio = 0.7f), label = "onbW")
                        val col by animateColorAsState(if (active) AnchorColors.Primary else AnchorColors.Border, tween(250), label = "onbC")
                        Box(modifier = Modifier.height(8.dp).width(width).clip(RoundedCornerShape(50)).background(col))
                    }
                }
                TextButton(onClick = { onFinish(userName.trim().ifBlank { "Kawan" }, sosWhitelist) }) {
                    Text("Lewati", color = AnchorColors.TextSecondary)
                }
            }

            // Animated Step Content
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { if (targetState > initialState) it / 4 else -it / 4 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { if (targetState > initialState) -it / 5 else it / 5 })
                },
                modifier = Modifier.weight(1f),
                label = "onboardingStep"
            ) { cur ->
                when (cur) {
                    0 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BreathingGlowOrb(color = AnchorColors.PrimaryLight, size = 148.dp)
                                Surface(
                                    shape = CircleShape,
                                    color = AnchorColors.Surface,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.size(96.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Spa, contentDescription = null, tint = AnchorColors.Primary, modifier = Modifier.size(46.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                            Text("Selamat Datang di Anchor", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Teman tenangmu untuk menjaga diri, berdzikir saat dorongan datang, dan membangun hari yang produktif.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = AnchorColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(26.dp))
                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it },
                                label = { Text("Nama panggilanmu") },
                                placeholder = { Text("Misal: Raka") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(shape = CircleShape, color = AnchorColors.PrimaryDim, modifier = Modifier.size(72.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Shield, contentDescription = null, tint = AnchorColors.Primary, modifier = Modifier.size(36.dp))
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Text("Aktifkan Proteksi Inti", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Agar auto-block Play Store, browser, dan Hard Lock SOS bekerja maksimal di HP-mu.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            AnchorCard(cornerRadius = 22.dp) {
                                OnbPermRow("Accessibility Service", "Wajib untuk Lockout & blokir", accEnabled) {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = AnchorColors.Border)
                                OnbPermRow("Device Admin", "Cegah uninstall impulsif", adminEnabled) {
                                    val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ComponentName(context, AnchorDeviceAdminReceiver::class.java))
                                        putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Membantu mencegah uninstall impulsif.")
                                    }
                                    runCatching { context.startActivity(i) }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = AnchorColors.Border)
                                OnbPermRow("Abaikan Optimasi Baterai", "Agar penjaga tidak dimatikan", batteryIgnored) {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = AnchorColors.Border)
                                    OnbPermRow("Notifikasi Pengingat", "Check-in & deadline lomba", notifGranted) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(shape = CircleShape, color = AnchorColors.WarmDim, modifier = Modifier.size(72.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Apps, contentDescription = null, tint = AnchorColors.Warm, modifier = Modifier.size(36.dp))
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Text("Pilih Whitelist SOS", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Saat Hard Lock SOS aktif, hanya aplikasi di daftar ini yang tetap bisa kamu buka (misal Telepon, Maps, WhatsApp).",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(20.dp))
                            OutlinedButton(
                                onClick = { showPicker = true },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, AnchorColors.Primary),
                                modifier = Modifier.fillMaxWidth().height(50.dp)
                            ) {
                                Icon(Icons.Default.Apps, contentDescription = null, tint = AnchorColors.Primary)
                                Spacer(Modifier.width(8.dp))
                                Text("Atur Whitelist (${sosWhitelist.size} aplikasi)", color = AnchorColors.Primary, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "Semua pengaturan lain bisa diubah kapan saja lewat tab Settings.",
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom Navigation Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.weight(0.55f).height(52.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        shape = RoundedCornerShape(50)
                    ) { Text("Kembali", maxLines = 1, softWrap = false) }
                }
                Button(
                    onClick = {
                        if (step < 2) step += 1
                        else onFinish(userName.trim().ifBlank { "Kawan" }, sosWhitelist)
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Primary)
                ) {
                    Text(
                        if (step < 2) "Lanjut" else "Mulai Bersama Anchor",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showPicker) {
        AppPickerDialog(
            title = "Whitelist SOS Lockout",
            selectedPackages = sosWhitelist,
            onDismiss = { showPicker = false },
            onSave = { selected ->
                sosWhitelist = selected
                showPicker = false
            }
        )
    }
}

@Composable
private fun OnbPermRow(title: String, subtitle: String, granted: Boolean, onTap: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onTap() }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            if (granted) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = if (granted) AnchorColors.Primary else AnchorColors.Warm,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall)
        }
        Text(
            if (granted) "Aktif" else "Atur",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (granted) AnchorColors.Primary else AnchorColors.Warm
        )
    }
}
