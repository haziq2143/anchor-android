package com.anchor.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.anchor.app.data.local.AnchorSettings
import com.anchor.app.data.local.CompanionMessageEntity
import com.anchor.app.data.local.CompanionProvider
import com.anchor.app.ui.theme.AnchorColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CompanionAvatar(
    name: String,
    photoPath: String?,
    sizeDp: Int = 40
) {
    val fileExists = remember(photoPath) { !photoPath.isNullOrBlank() && File(photoPath).exists() }
    if (fileExists) {
        AsyncImage(
            model = File(photoPath!!),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(AnchorColors.PrimaryDim)
        )
    } else {
        val initial = name.trim().firstOrNull()?.uppercase() ?: "A"
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(AnchorColors.Primary, AnchorColors.PrimaryLight))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (sizeDp * 0.44f).sp
            )
        }
    }
}

@Composable
fun CompanionChatScreen(
    settings: AnchorSettings,
    messages: List<CompanionMessageEntity>,
    isSending: Boolean,
    isLockoutOverlay: Boolean = false,
    onClose: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onSendMessage: (String) -> Unit,
    onSummarizeToJournal: ((asMemory: Boolean) -> Unit)? = null,
    onClearHistory: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSummarizeDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                draft = if (draft.isBlank()) spoken else "$draft $spoken"
            }
        }
    }

    val hasApiKey = settings.companionApiKey.isNotBlank()
    val modeBadge = if (hasApiKey) {
        if (settings.companionProvider == CompanionProvider.GROQ) "Groq AI" else "Gemini AI"
    } else {
        "Offline"
    }

    LaunchedEffect(messages.size, isSending) {
        if (messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.size - 1) }
        }
    }

    val quickChips = remember(isLockoutOverlay) {
        if (isLockoutOverlay) {
            listOf("Lagi bosan", "Hampir goyah", "Capek banget", "Stres", "Kesepian", "Tadi kepancing buka app")
        } else {
            listOf("Lagi bosan", "Hampir goyah", "Capek banget", "Stres", "Mau evaluasi hari ini")
        }
    }

    val lastUserMsg = remember(messages) {
        messages.lastOrNull { it.role == "user" }?.content
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AnchorColors.Bg, AnchorColors.BgBottom)))
            .imePadding()
    ) {
        // Header
        Surface(
            color = AnchorColors.Surface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = AnchorColors.TextPrimary)
                }
                CompanionAvatar(name = settings.companionName, photoPath = settings.companionAvatarPath, sizeDp = 40)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = settings.companionName.ifBlank { "Mentor Anchor" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasApiKey) AnchorColors.PrimaryDim else AnchorColors.SurfaceElevated
                        ) {
                            Text(
                                text = modeBadge,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasApiKey) AnchorColors.Primary else AnchorColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (isLockoutOverlay) {
                            Text("Lockout aktif", style = MaterialTheme.typography.labelSmall, color = AnchorColors.Danger)
                        }
                    }
                }
                if (onSummarizeToJournal != null && !lastUserMsg.isNullOrBlank()) {
                    IconButton(onClick = { showSummarizeDialog = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = "Rangkum ke Jurnal / Memory Vault", tint = AnchorColors.Warm)
                    }
                }
                if (messages.isNotEmpty()) {
                    IconButton(onClick = { showClearConfirm = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Hapus riwayat", tint = AnchorColors.TextMuted)
                    }
                }
                if (onOpenSettings != null) {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Settings, contentDescription = "Atur karakter & API", tint = AnchorColors.TextSecondary)
                    }
                }
            }
        }

        // Tip strip when running Offline without API key
        if (!hasApiKey && onOpenSettings != null) {
            Surface(
                color = AnchorColors.WarmDim,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSettings() }
            ) {
                Text(
                    text = "Mode Offline aktif. Ketuk di sini untuk mengatur karakter & panduan API Key AI gratis (Gemini/Groq).",
                    fontSize = 11.sp,
                    color = AnchorColors.Warm,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = AnchorColors.Surface,
                        border = BorderStroke(1.dp, AnchorColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompanionAvatar(name = settings.companionName, photoPath = settings.companionAvatarPath, sizeDp = 56)
                            Text(
                                text = "Hai ${settings.userName.ifBlank { "Kawan" }}, aku ${settings.companionName.ifBlank { "Mentor Anchor" }}.",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Cerita apa pun yang lagi kamu rasakan — bosan, stres, capek, atau hampir goyah. Pilih tombol cepat di bawah atau ketik langsung.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                val timeStr = remember(msg.createdAt) {
                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.createdAt))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (!isUser) {
                        CompanionAvatar(name = settings.companionName, photoPath = settings.companionAvatarPath, sizeDp = 28)
                        Spacer(Modifier.width(6.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ),
                        color = if (isUser) AnchorColors.Primary else AnchorColors.Surface,
                        border = if (isUser) null else BorderStroke(1.dp, AnchorColors.Border),
                        modifier = Modifier.widthIn(max = 280.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                            Text(
                                text = msg.content,
                                color = if (isUser) Color.White else AnchorColors.TextPrimary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (isUser) timeStr else "${msg.modeLabel} • $timeStr",
                                fontSize = 9.sp,
                                color = if (isUser) Color.White.copy(alpha = 0.78f) else AnchorColors.TextMuted
                            )
                        }
                    }
                }
            }

            if (isSending) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompanionAvatar(name = settings.companionName, photoPath = settings.companionAvatarPath, sizeDp = 28)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AnchorColors.Surface,
                            border = BorderStroke(1.dp, AnchorColors.Border)
                        ) {
                            Text(
                                text = "${settings.companionName.ifBlank { "Mentor" }} sedang mengetik...",
                                style = MaterialTheme.typography.labelSmall,
                                color = AnchorColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick mood chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickChips.forEach { chip ->
                AssistChip(
                    onClick = {
                        if (!isSending) onSendMessage(chip)
                    },
                    label = { Text(chip, fontSize = 11.sp) }
                )
            }
        }

        // Input bar
        Surface(
            color = AnchorColors.Surface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Tulis perasaan atau pertanyaanmu...", fontSize = 13.sp) },
                    maxLines = 3,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Ceritakan apa yang kamu rasakan...")
                            }
                            voiceLauncher.launch(intent)
                        }
                    },
                    enabled = !isSending,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Input suara", tint = AnchorColors.Primary)
                }
                FilledIconButton(
                    onClick = {
                        val clean = draft.trim()
                        if (clean.isNotEmpty() && !isSending) {
                            draft = ""
                            onSendMessage(clean)
                        }
                    },
                    enabled = draft.isNotBlank() && !isSending,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = AnchorColors.Primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", tint = Color.White)
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Hapus Riwayat Chat?") },
            text = { Text("Semua pesan konsultasi lokal dengan ${settings.companionName} akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearConfirm = false
                }) { Text("Hapus", color = AnchorColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Batal") }
            }
        )
    }

    if (showSummarizeDialog && onSummarizeToJournal != null) {
        AlertDialog(
            onDismissRequest = { showSummarizeDialog = false },
            containerColor = AnchorColors.Surface,
            title = { Text("Rangkum Obrolan") },
            text = {
                Text(
                    "Simpan ringkasan percakapan ini ke mana? (Kalau API Key aktif, dirangkum otomatis oleh AI; kalau offline, dirangkum lokal.)",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onSummarizeToJournal(true)
                        showSummarizeDialog = false
                    }) { Text("Memory Vault", color = AnchorColors.Warm) }
                    Button(
                        onClick = {
                            onSummarizeToJournal(false)
                            showSummarizeDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Primary)
                    ) { Text("Trigger Journal") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSummarizeDialog = false }) { Text("Batal") }
            }
        )
    }
}
