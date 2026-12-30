package com.anchor.app.ui.screens

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.anchor.app.AnchorApplication
import com.anchor.app.ui.theme.AnchorColors
import com.anchor.app.ui.theme.AnchorTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

object FrictionMode {
    const val DELAY = "DELAY"
    const val FOCUS_LOCK = "FOCUS_LOCK"
    const val BUDGET_EXCEEDED = "BUDGET_EXCEEDED"
    const val NIGHT_GUARD_BYPASS = "NIGHT_GUARD_BYPASS"
}

class FrictionActivity : ComponentActivity() {

    private data class MathProblem(val a: Int, val b: Int, val isAdd: Boolean) {
        val label: String get() = if (isAdd) "$a + $b = ?" else "$a - $b = ?"
        val answer: Int get() = if (isAdd) a + b else a - b
    }

    private val commitmentParagraph =
        "Saya sadar dorongan ini hanya sementara dan saya memilih untuk menghargai waktu serta masa depan saya sendiri hari ini."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetPkg = intent.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        val mode = intent.getStringExtra(EXTRA_MODE) ?: FrictionMode.DELAY
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY_SECONDS, 12).coerceIn(5, 30)
        val app = application as AnchorApplication

        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(targetPkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(targetPkg.ifBlank { "aplikasi ini" })

        setContent {
            AnchorTheme {
                when (mode) {
                    FrictionMode.DELAY -> {
                        var left by remember { mutableIntStateOf(delaySeconds) }
                        LaunchedEffect(Unit) {
                            while (left > 0) {
                                delay(1000L)
                                left -= 1
                            }
                        }
                        DelayFrictionContent(
                            appLabel = appLabel,
                            secondsLeft = left,
                            onCancel = {
                                goHome()
                                finish()
                            },
                            onProceed = {
                                lifecycleScope.launch {
                                    app.lockoutManager.grantTemporaryAppPass(targetPkg, 5)
                                    launchTargetApp(targetPkg)
                                    finish()
                                }
                            }
                        )
                    }
                    else -> {
                        val title = when (mode) {
                            FrictionMode.BUDGET_EXCEEDED -> "Kuota Harian Habis"
                            FrictionMode.NIGHT_GUARD_BYPASS -> "Night Guard Aktif"
                            else -> "Sesi Fokus Sedang Berjalan"
                        }
                        val subtitle = when (mode) {
                            FrictionMode.BUDGET_EXCEEDED -> "Waktu harian untuk $appLabel sudah habis. Untuk membuka darurat, selesaikan tantangan anti-bypass."
                            FrictionMode.NIGHT_GUARD_BYPASS -> "Sekarang jam rawan. Untuk mengakses $appLabel sementara, selesaikan tantangan anti-bypass."
                            else -> "Sesi fokus belum selesai. Yakin mau membuka $appLabel?"
                        }
                        AntiBypassChallengeContent(
                            title = title,
                            subtitle = subtitle,
                            commitmentText = commitmentParagraph,
                            onCancel = {
                                goHome()
                                finish()
                            },
                            onUnlocked = {
                                lifecycleScope.launch {
                                    when (mode) {
                                        FrictionMode.BUDGET_EXCEEDED -> {
                                            app.lockoutManager.grantBudgetBypass(targetPkg, 10)
                                            app.lockoutManager.grantTemporaryAppPass(targetPkg, 10)
                                        }
                                        FrictionMode.NIGHT_GUARD_BYPASS -> {
                                            app.lockoutManager.grantNightGuardBypass(15)
                                        }
                                        else -> {
                                            app.lockoutManager.grantTemporaryAppPass(targetPkg, 5)
                                        }
                                    }
                                    launchTargetApp(targetPkg)
                                    finish()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(home)
    }

    private fun launchTargetApp(pkg: String) {
        if (pkg.isBlank()) return
        val launch = packageManager.getLaunchIntentForPackage(pkg) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(launch) }
    }

    @Composable
    private fun DelayFrictionContent(
        appLabel: String,
        secondsLeft: Int,
        onCancel: () -> Unit,
        onProceed: () -> Unit
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AnchorColors.Bg)
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.HourglassBottom,
                contentDescription = null,
                tint = AnchorColors.Warm,
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Yakin mau buka $appLabel?",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Atau lagi bosan dan capek doang? Tarik napas pelan dulu.",
                style = MaterialTheme.typography.bodyLarge,
                color = AnchorColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = if (secondsLeft > 0) "$secondsLeft" else "✓",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp),
                color = if (secondsLeft > 0) AnchorColors.Warm else AnchorColors.Primary
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Primary)
            ) {
                Text("Tidak jadi, kembali", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onProceed,
                enabled = secondsLeft == 0,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(if (secondsLeft > 0) "Tunggu $secondsLeft detik..." else "Tetap buka (5 menit)")
            }
        }
    }

    @Composable
    private fun AntiBypassChallengeContent(
        title: String,
        subtitle: String,
        commitmentText: String,
        onCancel: () -> Unit,
        onUnlocked: () -> Unit
    ) {
        val clipboard = LocalClipboardManager.current
        var useMathMode by remember { mutableStateOf(true) }

        val problems = remember {
            List(5) {
                val a = Random.nextInt(18, 95)
                val b = Random.nextInt(11, 49)
                MathProblem(maxOf(a, b), minOf(a, b), Random.nextBoolean())
            }
        }
        val answers = remember { mutableStateListOf("", "", "", "", "") }
        var typedCommitment by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AnchorColors.Bg)
                .padding(22.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Default.Lock, contentDescription = null, tint = AnchorColors.Danger, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = useMathMode,
                    onClick = { useMathMode = true; errorMsg = null },
                    label = { Text("5 Soal Hitungan") }
                )
                FilterChip(
                    selected = !useMathMode,
                    onClick = { useMathMode = false; errorMsg = null },
                    label = { Text("Ketik Komitmen") }
                )
            }

            Spacer(Modifier.height(16.dp))

            if (useMathMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AnchorColors.Surface,
                    border = BorderStroke(1.dp, AnchorColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        problems.forEachIndexed { idx, p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(p.label, style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = answers[idx],
                                    onValueChange = { answers[idx] = it.filter { ch -> ch.isDigit() || ch == '-' } },
                                    modifier = Modifier.width(100.dp),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AnchorColors.Surface,
                    border = BorderStroke(1.dp, AnchorColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Ketik ulang persis kalimat ini (paste dinonaktifkan):", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            commitmentText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AnchorColors.Warm
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = typedCommitment,
                            onValueChange = { newText ->
                                // Prevent paste jumps
                                if (newText.length - typedCommitment.length > 3) {
                                    clipboard.setText(AnnotatedString(""))
                                    errorMsg = "Copy-paste dinonaktifkan. Ketik manual dengan sadar."
                                } else {
                                    typedCommitment = newText
                                    errorMsg = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                            placeholder = { Text("Mulai ketik di sini...") }
                        )
                    }
                }
            }

            errorMsg?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, color = AnchorColors.Danger, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Primary)
            ) {
                Text("Batal & Kembali Aman", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    if (useMathMode) {
                        val allCorrect = problems.indices.all { i -> answers[i].toIntOrNull() == problems[i].answer }
                        if (allCorrect) onUnlocked() else errorMsg = "Ada jawaban yang belum tepat. Cek ulang."
                    } else {
                        if (typedCommitment.trim().equals(commitmentText.trim(), ignoreCase = true)) {
                            onUnlocked()
                        } else {
                            errorMsg = "Kalimat belum sama persis."
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Verifikasi & Buka Sementara")
            }
        }
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"
    }
}
