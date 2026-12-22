package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import com.example.ui.design.LedgerIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.FinanceViewModel
import com.example.ui.design.Ledger
import com.example.ui.design.LedgerHeaderBand
import com.example.ui.design.LedgerShapes
import com.example.ui.design.LedgerSpace
import com.example.ui.design.LedgerStroke
import com.example.ui.design.LedgerType
import com.example.ui.design.MotionPreset
import com.example.ui.design.ledgerSpec
import com.example.ui.util.AppStrings
import com.example.ui.util.V3Strings

@Composable
fun AuthScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier,
    onTriggerBiometric: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = Ledger.colors
    val biometricsEnabled by viewModel.biometricsEnabled.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    var enteredPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var showErrorMessage by remember { mutableStateOf(false) }
    var lockoutSeconds by remember { mutableIntStateOf(viewModel.pinLockoutRemainingSeconds()) }
    var hasAutoPrompted by rememberSaveable { mutableStateOf(false) }

    val isBiometricSupported = remember(context) {
        runCatching {
            val biometricManager = BiometricManager.from(context)
            biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
    }

    LaunchedEffect(Unit) {
        if (biometricsEnabled && isBiometricSupported && !hasAutoPrompted) {
            hasAutoPrompted = true
            kotlinx.coroutines.delay(500)
            onTriggerBiometric?.invoke()
        }
    }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            kotlinx.coroutines.delay(1000)
            lockoutSeconds = viewModel.pinLockoutRemainingSeconds()
        }
    }

    LaunchedEffect(pinError) {
        if (pinError) {
            showErrorMessage = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            kotlinx.coroutines.delay(1000)
            enteredPin = ""
            pinError = false
        }
    }

    val handleDigitInput = { digit: String ->
        if (enteredPin.length < 4 && !pinError && lockoutSeconds == 0) {
            showErrorMessage = false
            enteredPin += digit
            if (enteredPin.length == 4) {
                val success = viewModel.login(enteredPin)
                if (!success) {
                    pinError = true
                    lockoutSeconds = viewModel.pinLockoutRemainingSeconds()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.paper),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LedgerHeaderBand(
            containerColor = colors.headerBg,
            contentColor = colors.onHeaderBg,
            contentPadding = PaddingValues(horizontal = LedgerSpace.xl, vertical = LedgerSpace.xl),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val colorSpec = ledgerSpec<androidx.compose.ui.graphics.Color>(MotionPreset.Follow)
                val badgeBg by animateColorAsState(
                    targetValue = if (showErrorMessage) colors.stamp else colors.yellow,
                    animationSpec = colorSpec,
                    label = "auth_badge_bg",
                )
                val badgeFg by animateColorAsState(
                    targetValue = if (showErrorMessage) colors.onStamp else colors.onYellow,
                    animationSpec = colorSpec,
                    label = "auth_badge_fg",
                )
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(LedgerShapes.card)
                        .background(badgeBg)
                        .border(LedgerStroke.border, colors.ink, LedgerShapes.card),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (showErrorMessage) Icons.Default.Lock else LedgerIcons.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = badgeFg,
                    )
                }

                Spacer(Modifier.height(LedgerSpace.md))

                Text(
                    text = AppStrings.authAppTitle(appLanguage),
                    style = LedgerType.screenTitle,
                    color = colors.onHeaderBg,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )

                Spacer(Modifier.height(LedgerSpace.xs))

                Text(
                    text = AppStrings.authAppSubtitle(appLanguage),
                    style = LedgerType.rowMeta,
                    color = colors.onHeaderBg,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .navigationBarsPadding()
                .padding(horizontal = LedgerSpace.xl, vertical = LedgerSpace.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(LedgerSpace.xs))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val colorSpec = ledgerSpec<androidx.compose.ui.graphics.Color>(MotionPreset.Follow)
                    val floatSpec = ledgerSpec<Float>(MotionPreset.Follow)
                    for (i in 0 until 4) {
                        val active = i < enteredPin.length
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                pinError -> colors.stamp
                                active -> colors.cobalt
                                else -> colors.card
                            },
                            animationSpec = colorSpec,
                            label = "dot_color_$i",
                        )
                        val dotScale by animateFloatAsState(
                            targetValue = if (active || pinError) 1.15f else 1f,
                            animationSpec = floatSpec,
                            label = "dot_scale_$i",
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .graphicsLayer {
                                    scaleX = dotScale
                                    scaleY = dotScale
                                }
                                .background(dotColor, CircleShape)
                                .border(LedgerStroke.border, colors.ink, CircleShape),
                        )
                    }
                }

                Spacer(Modifier.height(LedgerSpace.md))

                Text(
                    text = when {
                        lockoutSeconds > 0 -> AppStrings.authPinLocked(appLanguage, lockoutSeconds)
                        showErrorMessage -> AppStrings.authPinIncorrect(appLanguage)
                        enteredPin.isEmpty() -> AppStrings.authEnterPinPrompt(appLanguage)
                        else -> AppStrings.authVerifying(appLanguage)
                    },
                    style = LedgerType.rowMeta,
                    color = if (showErrorMessage || lockoutSeconds > 0) colors.stamp else colors.inkMuted,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                modifier = Modifier.padding(bottom = LedgerSpace.lg),
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                )

                rows.forEach { rowKeys ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowKeys.forEach { digit ->
                            KeypadButton(
                                text = digit,
                                modifier = Modifier.weight(1f),
                                onClick = { handleDigitInput(digit) },
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(LedgerSpace.md),
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        IconButton(
                            onClick = {
                                if (enteredPin.isNotEmpty() && !pinError) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    enteredPin = enteredPin.dropLast(1)
                                }
                            },
                        ) {
                            Icon(
                                imageVector = LedgerIcons.Backspace,
                                contentDescription = V3Strings.backLabel(appLanguage),
                                tint = colors.ink,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    KeypadButton(
                        text = "0",
                        modifier = Modifier.weight(1f),
                        onClick = { handleDigitInput("0") },
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (biometricsEnabled && isBiometricSupported) {
                            val bioInteraction = remember { MutableInteractionSource() }
                            val bioPressed by bioInteraction.collectIsPressedAsState()
                            val bioScale by animateFloatAsState(
                                targetValue = if (bioPressed) 0.97f else 1f,
                                animationSpec = ledgerSpec(MotionPreset.Follow),
                                label = "bio_scale",
                            )
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .graphicsLayer {
                                        scaleX = bioScale
                                        scaleY = bioScale
                                    }
                                    .clip(LedgerShapes.button)
                                    .background(colors.cobaltSoft)
                                    .border(LedgerStroke.border, colors.ink, LedgerShapes.button)
                                    .clickable(
                                        interactionSource = bioInteraction,
                                        indication = ripple(color = colors.cobalt),
                                        role = Role.Button,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTriggerBiometric?.invoke()
                                        },
                                    )
                                    .testTag("biometric_unlocked_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = LedgerIcons.Fingerprint,
                                    contentDescription = V3Strings.settingsBiometricTitle(appLanguage),
                                    tint = colors.ink,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeypadButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Ledger.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = ledgerSpec(MotionPreset.Follow),
        label = "keypad_scale_$text",
    )
    val bg by animateColorAsState(
        targetValue = if (isPressed) colors.cobaltSoft else colors.card,
        animationSpec = ledgerSpec(MotionPreset.Follow),
        label = "keypad_bg_$text",
    )

    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(LedgerShapes.button)
            .background(bg)
            .border(LedgerStroke.border, colors.ink, LedgerShapes.button)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = colors.cobalt),
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .testTag("keypad_btn_$text"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = LedgerType.amount.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
    }
}
