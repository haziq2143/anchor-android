package com.anchor.app.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.anchor.app.ui.theme.AnchorColors

@Composable
fun AppLockScreen(
    expectedPin: String,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun launchBiometric() {
        val activity = context as? FragmentActivity ?: return
        val bm = BiometricManager.from(context)
        if (bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK) != BiometricManager.BIOMETRIC_SUCCESS) {
            error = "Biometrik belum tersedia di perangkat ini."
            return
        }
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    error = errString.toString()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Anchor")
            .setSubtitle("Gunakan sidik jari untuk masuk")
            .setNegativeButtonText("Gunakan PIN")
            .build()
        prompt.authenticate(info)
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) launchBiometric()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnchorColors.Bg)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = AnchorColors.Primary, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text("Anchor Terkunci", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text("Masukkan PIN 4 digit atau sidik jari.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = pinInput,
            onValueChange = {
                if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                    pinInput = it
                    error = null
                    if (it.length == 4 && expectedPin.isNotEmpty()) {
                        if (it == expectedPin) onUnlocked() else {
                            error = "PIN salah."
                            pinInput = ""
                        }
                    }
                }
            },
            label = { Text("PIN 4 Digit") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.width(200.dp)
        )

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = AnchorColors.Danger, style = MaterialTheme.typography.bodyMedium)
        }

        if (expectedPin.isBlank()) {
            Spacer(Modifier.height(14.dp))
            Button(onClick = onUnlocked) {
                Text("Masuk (PIN belum disetel)", fontWeight = FontWeight.SemiBold)
            }
        }

        if (biometricEnabled) {
            Spacer(Modifier.height(20.dp))
            OutlinedButton(onClick = ::launchBiometric, shape = RoundedCornerShape(50)) {
                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = AnchorColors.Primary)
                Spacer(Modifier.width(8.dp))
                Text("Gunakan Sidik Jari", color = AnchorColors.Primary)
            }
        }
    }
}
