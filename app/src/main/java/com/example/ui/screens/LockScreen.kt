package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.data.model.UserPreferences
import com.example.security.PinSecurityManager

@Composable
fun AppLockScreen(
    preferences: UserPreferences,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit,
    onVerifyRecovery: (answer: String, newPin: String?) -> Boolean
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val haptics = LocalHapticFeedback.current
    var pinInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    val biometricReady = remember(context, preferences.biometricEnabled) {
        preferences.biometricEnabled && PinSecurityManager.isBiometricAvailable(context) && activity != null
    }

    LaunchedEffect(biometricReady) {
        if (biometricReady && activity != null) {
            PinSecurityManager.authenticateWithBiometric(
                activity = activity,
                onSuccess = onBiometricSuccess,
                onError = { errorText = it }
            )
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(16.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = "DayNote Locked",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "DayNote is Locked",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Enter your PIN to open your private journal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    repeat(4) { idx ->
                        val filled = idx < pinInput.length
                        val dotColor by animateColorAsState(
                            targetValue = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            label = "pin_dot_color_$idx"
                        )
                        val dotScale by animateFloatAsState(
                            targetValue = if (filled) 1.2f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "pin_dot_scale_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
                if (errorText != null) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    errorText = null
                                    if (pinInput.length < 4) {
                                        val next = pinInput + digit
                                        pinInput = next
                                        if (next.length == 4) {
                                            if (!onVerifyPin(next)) {
                                                errorText = "Incorrect PIN. Please try again."
                                                pinInput = ""
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (biometricReady && activity != null) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                PinSecurityManager.authenticateWithBiometric(
                                    activity = activity,
                                    onSuccess = onBiometricSuccess,
                                    onError = { errorText = it }
                                )
                            },
                            modifier = Modifier
                                .size(70.dp)
                                .testTag("lock_biometric_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fingerprint,
                                contentDescription = "Unlock with biometric",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.size(70.dp))
                    }

                    PinKeyButton(
                        label = "0",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            errorText = null
                            if (pinInput.length < 4) {
                                val next = pinInput + "0"
                                pinInput = next
                                if (next.length == 4) {
                                    if (!onVerifyPin(next)) {
                                        errorText = "Incorrect PIN. Please try again."
                                        pinInput = ""
                                    }
                                }
                            }
                        }
                    )

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                        },
                        modifier = Modifier
                            .size(70.dp)
                            .testTag("lock_backspace_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                            contentDescription = "Delete digit"
                        )
                    }
                }
            }

            if (preferences.recoveryQuestion.isNotBlank()) {
                TextButton(
                    onClick = { showRecoveryDialog = true },
                    modifier = Modifier.testTag("lock_forgot_pin_btn")
                ) {
                    Text("Forgot PIN? Recover access")
                }
            } else {
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showRecoveryDialog) {
        var answer by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var recoveryError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            shape = MaterialTheme.shapes.large,
            title = { Text("Recover Journal Access") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = preferences.recoveryQuestion,
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it; recoveryError = null },
                        label = { Text("Recovery Answer") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) newPin = it },
                        label = { Text("New 4-digit PIN (or leave blank to disable)") },
                        singleLine = true
                    )
                    if (recoveryError != null) {
                        Text(recoveryError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val targetPin = if (newPin.length == 4) newPin else if (newPin.isEmpty()) null else {
                        recoveryError = "Enter 4 digits or leave blank"
                        return@Button
                    }
                    if (!onVerifyRecovery(answer, targetPin)) {
                        recoveryError = "Recovery answer does not match."
                    } else {
                        showRecoveryDialog = false
                    }
                }) {
                    Text("Verify & Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PinKeyButton(label: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pin_key_scale"
    )
    Surface(
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .testTag("pin_key_$label"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
