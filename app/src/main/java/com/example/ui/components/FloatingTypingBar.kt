package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.theme.DeskLinkTheme
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay

private const val IME_SENTINEL = " "

@Composable
fun FloatingTypingBar(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeskLinkTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    val isVisible by viewModel.showFloatingKeyboard.collectAsState()
    val summonTick by viewModel.keyboardSummonTick.collectAsState()
    val isPcFieldActive by viewModel.isPcTextFieldActive.collectAsState()
    val isListening by viewModel.voiceDictationManager.isListening.collectAsState()
    val isCtrlActive by viewModel.isCtrlActive.collectAsState()
    val isAltActive by viewModel.isAltActive.collectAsState()
    val isShiftActive by viewModel.isShiftActive.collectAsState()
    val isWinActive by viewModel.isWinActive.collectAsState()

    var textInput by remember {
        mutableStateOf(TextFieldValue(IME_SENTINEL, TextRange(IME_SENTINEL.length)))
    }
    var hasSeenImeOpen by remember { mutableStateOf(false) }

    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    fun resetBuffer() {
        textInput = TextFieldValue(IME_SENTINEL, TextRange(IME_SENTINEL.length))
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voiceDictationManager.startListening()
        } else {
            Toast.makeText(context, "Microphone permission needed for voice typing", Toast.LENGTH_SHORT).show()
        }
    }

    // Summon or dismiss the native Android soft keyboard directly over the current page
    LaunchedEffect(isVisible, summonTick) {
        if (isVisible) {
            resetBuffer()
            hasSeenImeOpen = false
            delay(40)
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Exception) {}
        } else {
            hasSeenImeOpen = false
            try {
                focusManager.clearFocus()
                keyboardController?.hide()
            } catch (_: Exception) {}
            resetBuffer()
        }
    }

    // Auto-close the floating special-keys strip if the user dismisses the phone keyboard
    LaunchedEffect(isImeVisible, isVisible) {
        if (isVisible) {
            if (isImeVisible) {
                hasSeenImeOpen = true
            } else if (hasSeenImeOpen) {
                viewModel.closeFloatingKeyboard()
            }
        }
    }

    Box(modifier = modifier) {
        // Always-composed invisible IME bridge: zero visible input box on the phone.
        // Keystrokes, autocorrect, swipe words, Backspace & Enter stream directly to the PC.
        BasicTextField(
            value = textInput,
            onValueChange = { newValue ->
                val oldStr = textInput.text
                val newStr = newValue.text
                if (newStr.isEmpty()) {
                    viewModel.sendBackspace()
                    resetBuffer()
                } else {
                    viewModel.sendRealtimeTypingDiff(oldStr, newStr)
                    textInput = when {
                        newStr.length > 160 -> {
                            val trimmed = IME_SENTINEL + newStr.takeLast(80)
                            TextFieldValue(trimmed, TextRange(trimmed.length))
                        }
                        !newStr.startsWith(IME_SENTINEL) -> {
                            val normalized = IME_SENTINEL + newStr
                            TextFieldValue(normalized, TextRange(normalized.length))
                        }
                        else -> newValue
                    }
                }
            },
            singleLine = true,
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = true,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(
                onSend = {
                    viewModel.sendEnter()
                    resetBuffer()
                }
            ),
            modifier = Modifier
                .size(1.dp)
                .alpha(0f)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown &&
                        keyEvent.key == Key.Backspace &&
                        textInput.text.isEmpty()
                    ) {
                        viewModel.sendBackspace()
                        resetBuffer()
                        true
                    } else {
                        false
                    }
                }
                .testTag("invisible_ime_bridge")
        )

        // Sleek 1-row floating Special Keys strip hugging the top edge of the phone keyboard
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn() + slideInVertically(initialOffsetY = { 80 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { 80 }),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("floating_typing_bar")
        ) {
            Surface(
                color = colors.card.copy(alpha = 0.96f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    1.dp,
                    if (isPcFieldActive) colors.primary.copy(alpha = 0.7f) else colors.border
                ),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Live indicator dot
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp, end = 4.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isPcFieldActive || isListening) colors.green else colors.primary)
                    )

                    // Scrollable compact special keys row (48.dp touch targets)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StripKeyPill("Esc") { viewModel.sendKeyPress("esc") }
                        StripKeyPill("Tab") { viewModel.sendTab() }
                        StripKeyPill("Ctrl", isActive = isCtrlActive) { viewModel.toggleModifier("ctrl") }
                        StripKeyPill("Alt", isActive = isAltActive) { viewModel.toggleModifier("alt") }
                        StripKeyPill("Shift", isActive = isShiftActive) { viewModel.toggleModifier("shift") }
                        StripKeyPill("Win", isActive = isWinActive) { viewModel.toggleModifier("win") }
                        StripIconPill(
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace"
                        ) {
                            viewModel.sendBackspace()
                            resetBuffer()
                        }
                        StripIconPill(
                            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = colors.primary
                        ) {
                            viewModel.sendEnter()
                            resetBuffer()
                        }
                        StripIconPill(
                            icon = Icons.Rounded.Mic,
                            contentDescription = "Voice Dictate",
                            isActive = isListening,
                            activeColor = colors.green,
                            tint = colors.primary
                        ) {
                            if (isListening) {
                                viewModel.voiceDictationManager.stopListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.voiceDictationManager.startListening()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                            resetBuffer()
                        }
                        StripIconPill(
                            icon = Icons.Rounded.ContentPasteGo,
                            contentDescription = "Paste Clipboard"
                        ) {
                            viewModel.pastePhoneClipboardOnPc()
                            resetBuffer()
                        }
                    }

                    // Always-visible hide keyboard button (48.dp touch target)
                    StripIconPill(
                        icon = Icons.Rounded.KeyboardHide,
                        contentDescription = "Hide Keyboard",
                        tint = colors.textSecondary,
                        modifier = Modifier.testTag("btn_close_floating_keyboard")
                    ) {
                        viewModel.closeFloatingKeyboard()
                    }
                }
            }
        }
    }
}

@Composable
private fun StripKeyPill(
    label: String,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = DeskLinkTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) colors.primary else colors.surfaceVariant,
        border = BorderStroke(1.dp, if (isActive) colors.primary else colors.border.copy(alpha = 0.7f)),
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = MonoFontFamily,
                color = if (isActive) colors.onPrimary else colors.textPrimary,
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StripIconPill(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    activeColor: androidx.compose.ui.graphics.Color = DeskLinkTheme.colors.primaryContainer,
    tint: androidx.compose.ui.graphics.Color = DeskLinkTheme.colors.textPrimary,
    onClick: () -> Unit
) {
    val colors = DeskLinkTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (isActive) activeColor else colors.surfaceVariant,
        border = BorderStroke(1.dp, if (isActive) activeColor else colors.border.copy(alpha = 0.7f)),
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isActive) colors.onPrimary else tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
