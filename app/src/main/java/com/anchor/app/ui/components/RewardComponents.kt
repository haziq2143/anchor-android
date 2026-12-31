package com.anchor.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anchor.app.data.local.MilestoneReward
import com.anchor.app.data.local.RewardTargetType
import com.anchor.app.ui.theme.AnchorColors

fun rewardCurrentValue(
    reward: MilestoneReward,
    cleanDays: Int,
    level: Int,
    totalDzikir: Int
): Int = when (reward.targetType) {
    RewardTargetType.LEVEL -> level
    RewardTargetType.DZIKIR -> totalDzikir
    else -> cleanDays
}

fun rewardUnitLabel(targetType: String): String = when (targetType) {
    RewardTargetType.LEVEL -> "Level"
    RewardTargetType.DZIKIR -> "Dzikir"
    else -> "Hari Bersih"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddRewardDialog(
    initial: MilestoneReward? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, targetType: String, targetValue: Int, note: String) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var targetType by remember(initial?.id) { mutableStateOf(initial?.targetType ?: RewardTargetType.CLEAN_DAYS) }
    var targetValueText by remember(initial?.id) { mutableStateOf((initial?.targetValue ?: 7).toString()) }
    var note by remember(initial?.id) { mutableStateOf(initial?.note.orEmpty()) }

    val quickSuggestions = when (targetType) {
        RewardTargetType.LEVEL -> listOf(3, 5, 10, 15, 20)
        RewardTargetType.DZIKIR -> listOf(99, 297, 500, 1000, 3000)
        else -> listOf(3, 7, 14, 30, 60, 90)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = AnchorColors.Warm)
                Text(if (initial == null) "Tambah Self-Reward" else "Edit Self-Reward")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Jenis Target:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        RewardTargetType.CLEAN_DAYS to "Hari Bersih",
                        RewardTargetType.LEVEL to "Level",
                        RewardTargetType.DZIKIR to "Dzikir"
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = targetType == type,
                            onClick = {
                                targetType = type
                                targetValueText = when (type) {
                                    RewardTargetType.LEVEL -> "5"
                                    RewardTargetType.DZIKIR -> "297"
                                    else -> "7"
                                }
                            },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = targetValueText,
                    onValueChange = { targetValueText = it.filter(Char::isDigit) },
                    label = { Text("Target (${rewardUnitLabel(targetType)})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickSuggestions.forEach { n ->
                        SuggestionChip(
                            onClick = { targetValueText = n.toString() },
                            label = { Text("$n", fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Hadiah untuk diri sendiri") },
                    placeholder = { Text("Mis. Kopi susu, makan enak, buku baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Catatan / estimasi biaya (opsional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val targetVal = targetValueText.toIntOrNull() ?: 0
            Button(
                onClick = { onSave(title.trim(), targetType, targetVal, note.trim()) },
                enabled = title.isNotBlank() && targetVal > 0,
                colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Warm)
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
fun ClaimRewardDialog(
    reward: MilestoneReward,
    onDismiss: () -> Unit,
    onClaim: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Celebration, contentDescription = null, tint = AnchorColors.Warm)
                Text("Target Tercapai!")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "MasyaAllah, kamu berhasil mencapai target ${reward.targetValue} ${rewardUnitLabel(reward.targetType)}! Waktunya merayakan usahamu dengan:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AnchorColors.WarmDim,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            reward.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = AnchorColors.Warm
                        )
                        if (reward.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(reward.note, style = MaterialTheme.typography.labelSmall, color = AnchorColors.TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onClaim,
                colors = ButtonDefaults.buttonColors(containerColor = AnchorColors.Primary)
            ) { Text("Tandai Diklaim (+25 XP)", color = Color.White) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Nanti") }
        }
    )
}
