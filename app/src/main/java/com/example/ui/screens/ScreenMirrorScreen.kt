package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ControlCamera
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConnectionState
import com.example.ui.components.FloatingTypingBar
import com.example.ui.components.PcCursorOverlay
import com.example.ui.theme.DeskLinkTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class TouchControlMode {
    DIRECT_TOUCH, // TeamViewer/AnyDesk style: touch & drag directly maps cursor to point on PC
    TRACKPAD,     // Relative delta movement
    DRAG_LOCK     // Holds left mouse button down while dragging
}

@Composable
fun ScreenMirrorScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val colors = DeskLinkTheme.colors
    val bitmap by viewModel.currentScreenBitmap.collectAsState()
    val isStreaming by viewModel.isScreenStreamingActive.collectAsState()
    val connectionState by viewModel.effectiveConnectionState.collectAsState()
    val latencyMs by viewModel.client.latencyMs.collectAsState()
    val isFullScreen by viewModel.isMirrorFullScreen.collectAsState()
    val isTextFieldFocused by viewModel.isPcTextFieldActive.collectAsState()
    val isFloatingKeyboardOpen by viewModel.showFloatingKeyboard.collectAsState()
    val pcCursor by viewModel.pcCursorState.collectAsState()

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var imageContainerSize by remember { mutableStateOf(IntSize.Zero) }

    var selectedQuality by remember { mutableStateOf("Balanced") }
    var touchMode by remember { mutableStateOf(TouchControlMode.DIRECT_TOUCH) }
    var showOverlayControls by remember { mutableStateOf(true) }
    var showFullscreenHint by remember { mutableStateOf(false) }

    // Visual click pulse on the live PC cursor
    var showCursorClickPulse by remember { mutableStateOf(false) }

    LaunchedEffect(showCursorClickPulse) {
        if (showCursorClickPulse) {
            delay(260)
            showCursorClickPulse = false
        }
    }

    // Handle Back Button in Full Screen: cleanly exit full screen mode
    BackHandler(enabled = isFullScreen) {
        viewModel.setMirrorFullScreen(false)
    }

    LaunchedEffect(isFullScreen) {
        if (isFullScreen) {
            showFullscreenHint = true
            delay(3500)
            showFullscreenHint = false
        }
    }

    // Compute rendered image frame inside container (ContentScale.Fit)
    fun computeImageFrame(): List<Float> {
        val containerW = imageContainerSize.width.toFloat()
        val containerH = imageContainerSize.height.toFloat()
        val bmp = bitmap
        return if (bmp != null && bmp.width > 0 && bmp.height > 0) {
            val aspectBmp = bmp.width.toFloat() / bmp.height.toFloat()
            val aspectContainer = containerW / containerH
            if (aspectContainer > aspectBmp) {
                val rH = containerH
                val rW = containerH * aspectBmp
                listOf(rW, rH, (containerW - rW) / 2f, 0f)
            } else {
                val rW = containerW
                val rH = containerW / aspectBmp
                listOf(rW, rH, 0f, (containerH - rH) / 2f)
            }
        } else {
            listOf(containerW, containerH, 0f, 0f)
        }
    }

    // Exact touch offset -> normalized PC coordinates (0.0 to 1.0)
    fun calculateNormalizedCoords(touchOffset: Offset): Pair<Float, Float>? {
        if (imageContainerSize.width <= 0 || imageContainerSize.height <= 0) return null
        val containerW = imageContainerSize.width.toFloat()
        val containerH = imageContainerSize.height.toFloat()

        val centerDx = touchOffset.x - containerW / 2f
        val centerDy = touchOffset.y - containerH / 2f
        val unzoomedDx = (centerDx - panOffset.x) / zoomScale
        val unzoomedDy = (centerDy - panOffset.y) / zoomScale
        val localX = containerW / 2f + unzoomedDx
        val localY = containerH / 2f + unzoomedDy

        val (renderedW, renderedH, offsetX, offsetY) = computeImageFrame()
        val normX = ((localX - offsetX) / renderedW).coerceIn(0f, 1f)
        val normY = ((localY - offsetY) / renderedH).coerceIn(0f, 1f)
        return Pair(normX, normY)
    }

    // Exact inverse: normalized PC cursor coordinates -> screen overlay offset in container
    fun normToContainerOffset(normX: Float, normY: Float): Offset? {
        if (imageContainerSize.width <= 0 || imageContainerSize.height <= 0) return null
        val containerW = imageContainerSize.width.toFloat()
        val containerH = imageContainerSize.height.toFloat()
        val (renderedW, renderedH, offsetX, offsetY) = computeImageFrame()
        val localX = offsetX + normX * renderedW
        val localY = offsetY + normY * renderedH
        val screenX = containerW / 2f + (localX - containerW / 2f) * zoomScale + panOffset.x
        val screenY = containerH / 2f + (localY - containerH / 2f) * zoomScale + panOffset.y
        return Offset(screenX, screenY)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isFullScreen) Color.Black else colors.background)
            .testTag("screen_mirror_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isFullScreen) 0.dp else 10.dp)
        ) {
            // Header Controls (Visible only in Normal Mode)
            if (!isFullScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Compact Quality Switcher (SD / HD)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        QualityChip(
                            label = "SD",
                            isSelected = selectedQuality == "Balanced" || selectedQuality == "Speed",
                            onClick = {
                                selectedQuality = "Balanced"
                                viewModel.setScreenQuality(quality = 55, scale = 0.55f)
                            }
                        )
                        QualityChip(
                            label = "HD",
                            isSelected = selectedQuality == "HD",
                            onClick = {
                                selectedQuality = "HD"
                                viewModel.setScreenQuality(quality = 75, scale = 0.85f)
                            }
                        )
                    }

                    // Clean 48dp Action Buttons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (zoomScale > 1.05f) {
                            IconButton(
                                onClick = {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                            ) {
                                Icon(
                                    Icons.Default.FitScreen,
                                    contentDescription = "Reset Zoom",
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.toggleFloatingKeyboard() },
                            modifier = Modifier.testTag("btn_mirror_open_keyboard")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = "Open Keyboard",
                                tint = if (isTextFieldFocused) colors.green else colors.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.setMirrorFullScreen(true) },
                            modifier = Modifier.testTag("btn_toggle_fullscreen")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "Full Screen",
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Surface(
                            onClick = {
                                if (isStreaming) viewModel.stopScreenStream() else viewModel.startScreenStream()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isStreaming) colors.card else colors.primary,
                            border = if (isStreaming) androidx.compose.foundation.BorderStroke(1.dp, colors.border) else null,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("btn_toggle_screen_stream")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isStreaming) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isStreaming) "Stop Stream" else "Start Stream",
                                    tint = if (isStreaming) colors.textPrimary else colors.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Shared PC Screen Canvas (TeamViewer Touch & Gesture Remote Control)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(if (isFullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp))
                    .background(Color.Black)
                    .border(if (isFullScreen) 0.dp else 1.dp, colors.border, if (isFullScreen) RoundedCornerShape(0.dp) else RoundedCornerShape(14.dp))
                    .onGloballyPositioned { coordinates ->
                        imageContainerSize = coordinates.size
                    }
                    // 1. Pinch-to-zoom and two-finger pan/scroll gestures
                    .pointerInput(imageContainerSize) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (zoom != 1f) {
                                zoomScale = (zoomScale * zoom).coerceIn(1f, 4f)
                            }
                            if (zoomScale > 1f) {
                                val maxPanX = (imageContainerSize.width * (zoomScale - 1f)) / 2f
                                val maxPanY = (imageContainerSize.height * (zoomScale - 1f)) / 2f
                                panOffset = Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                    y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                )
                            } else {
                                panOffset = Offset.Zero
                            }
                        }
                    }
                    // 2. Direct Touch, Trackpad Relative Move, & Drag Pointer Tracking
                    .pointerInput(imageContainerSize, touchMode, zoomScale, panOffset) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downOffset = down.position

                            if (touchMode != TouchControlMode.TRACKPAD) {
                                val coords = calculateNormalizedCoords(downOffset)
                                if (coords != null) {
                                    viewModel.client.sendMouseMoveToNorm(coords.first, coords.second)
                                    if (touchMode == TouchControlMode.DRAG_LOCK) {
                                        viewModel.client.sendMouseClick("left", "down")
                                    }
                                }
                            }

                            do {
                                val event = awaitPointerEvent()
                                val pressedPointers = event.changes.filter { it.pressed }
                                if (pressedPointers.size == 1) {
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change != null && change.pressed) {
                                        if (touchMode == TouchControlMode.TRACKPAD) {
                                            val positionChange = change.positionChange()
                                            if (positionChange.x != 0f || positionChange.y != 0f) {
                                                viewModel.client.sendMouseMove(positionChange.x * 1.5f, positionChange.y * 1.5f)
                                            }
                                        } else {
                                            val currentCoords = calculateNormalizedCoords(change.position)
                                            if (currentCoords != null) {
                                                viewModel.client.sendMouseMoveToNorm(currentCoords.first, currentCoords.second)
                                            }
                                        }
                                    }
                                }
                            } while (pressedPointers.isNotEmpty())

                            if (touchMode == TouchControlMode.DRAG_LOCK) {
                                viewModel.client.sendMouseClick("left", "up")
                            }
                        }
                    }
                    // 3. Tap, Double Tap, and Long Press Gestures (clicks at real cursor in Pad mode)
                    .pointerInput(imageContainerSize, touchMode, zoomScale, panOffset, pcCursor.shape) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                viewModel.triggerHaptic(20)
                                showCursorClickPulse = true
                                if (touchMode != TouchControlMode.TRACKPAD) {
                                    val coords = calculateNormalizedCoords(tapOffset)
                                    if (coords != null) {
                                        viewModel.client.sendMouseMoveToNorm(coords.first, coords.second)
                                    }
                                }
                                viewModel.client.sendMouseClick("left", "click")

                                // Auto-open phone keyboard directly on the Screen page when clicking a text field
                                if (viewModel.prefs.autoOpenKeyboardOnClick) {
                                    viewModel.openFloatingKeyboard()
                                } else if (viewModel.prefs.autoOpenKeyboardOnTextField) {
                                    if (pcCursor.shape == "ibeam") {
                                        viewModel.openFloatingKeyboard()
                                    }
                                    viewModel.scheduleInputFocusCheck()
                                }
                            },
                            onDoubleTap = { tapOffset ->
                                viewModel.triggerHaptic(30)
                                showCursorClickPulse = true
                                if (touchMode != TouchControlMode.TRACKPAD) {
                                    val coords = calculateNormalizedCoords(tapOffset)
                                    if (coords != null) {
                                        viewModel.client.sendMouseMoveToNorm(coords.first, coords.second)
                                    }
                                }
                                viewModel.client.sendMouseClick("left", "double")
                                viewModel.scheduleInputFocusCheck()
                            },
                            onLongPress = { tapOffset ->
                                viewModel.triggerHaptic(50)
                                showCursorClickPulse = true
                                if (touchMode != TouchControlMode.TRACKPAD) {
                                    val coords = calculateNormalizedCoords(tapOffset)
                                    if (coords != null) {
                                        viewModel.client.sendMouseMoveToNorm(coords.first, coords.second)
                                    }
                                }
                                viewModel.client.sendMouseClick("right", "click")
                            }
                        )
                    }
                    .testTag("screen_canvas_box"),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = "Mirrored PC Screen Stream",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    )

                    // Live vector-sharp mirror of the real Windows PC cursor (position + shape)
                    normToContainerOffset(pcCursor.x, pcCursor.y)?.let { cursorPos ->
                        PcCursorOverlay(
                            cursor = pcCursor,
                            cursorScreenPosition = cursorPos,
                            showClickPulse = showCursorClickPulse,
                            modifier = Modifier.testTag("pc_cursor_overlay")
                        )
                    }
                } else {
                    // Ready / Connecting state
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        if (isStreaming) {
                            CircularProgressIndicator(color = Color(0xFF00E5FF), modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Connecting to PC Screen Stream...",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Local Wi-Fi or Bluetooth • Zero Internet Required",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Local Remote Desktop Ready",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "TeamViewer-style touch control • Works 100% offline without internet",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    if (connectionState is ConnectionState.Disconnected) {
                                        viewModel.startDemoMode()
                                    }
                                    viewModel.startScreenStream()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Start Live Screen Stream", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Full Screen Mode Overlay Controls
                if (isFullScreen) {
                    // Semi-transparent floating control pill on top right
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showOverlayControls,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut() + slideOutVertically(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface.copy(alpha = 0.88f))
                                .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Touch Mode Selector (48dp touch target)
                            IconButton(
                                onClick = {
                                    touchMode = when (touchMode) {
                                        TouchControlMode.DIRECT_TOUCH -> TouchControlMode.TRACKPAD
                                        TouchControlMode.TRACKPAD -> TouchControlMode.DRAG_LOCK
                                        TouchControlMode.DRAG_LOCK -> TouchControlMode.DIRECT_TOUCH
                                    }
                                    viewModel.triggerHaptic(15)
                                }
                            ) {
                                Icon(
                                    imageVector = when (touchMode) {
                                        TouchControlMode.DIRECT_TOUCH -> Icons.Default.TouchApp
                                        TouchControlMode.TRACKPAD -> Icons.Default.Mouse
                                        TouchControlMode.DRAG_LOCK -> Icons.Default.Lock
                                    },
                                    contentDescription = "Touch Mode",
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Quick Soft Keyboard (48dp touch target)
                            IconButton(
                                onClick = { viewModel.toggleFloatingKeyboard() }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Keyboard,
                                    contentDescription = "Keyboard",
                                    tint = if (isTextFieldFocused) colors.green else colors.textPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Reset Zoom (if zoomed)
                            if (zoomScale > 1.05f) {
                                IconButton(
                                    onClick = {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    }
                                ) {
                                    Icon(Icons.Default.FitScreen, contentDescription = "Fit Screen", tint = colors.primary, modifier = Modifier.size(20.dp))
                                }
                            }

                            // Exit Full Screen (48dp touch target)
                            IconButton(
                                onClick = { viewModel.setMirrorFullScreen(false) },
                                modifier = Modifier
                                    .background(colors.primaryContainer, RoundedCornerShape(10.dp))
                                    .testTag("btn_exit_fullscreen")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FullscreenExit,
                                    contentDescription = "Exit Full Screen",
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Transient Full Screen Hint Banner
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showFullscreenHint,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut() + slideOutVertically(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface.copy(alpha = 0.92f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Fullscreen, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Full Screen Active • Swipe back to exit",
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Smart Tap-to-Type Pill when a PC text field is active & keyboard is currently closed
                androidx.compose.animation.AnimatedVisibility(
                    visible = isTextFieldFocused && !isFloatingKeyboardOpen,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -24 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -24 }),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (isFullScreen) 66.dp else 10.dp)
                ) {
                    Surface(
                        onClick = { viewModel.openFloatingKeyboard() },
                        shape = RoundedCornerShape(20.dp),
                        color = colors.card.copy(alpha = 0.95f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primary),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("banner_mirror_pc_field_active")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.green)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PC Text Field Active • Tap to Type",
                                color = colors.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Bottom Quick Bar (Hidden in Full Screen or while the phone keyboard is open)
            if (!isFullScreen && !isFloatingKeyboardOpen) {
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.onLeftClick() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.card, contentColor = colors.textPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    ) {
                        Text("Left", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            touchMode = when (touchMode) {
                                TouchControlMode.DIRECT_TOUCH -> TouchControlMode.TRACKPAD
                                TouchControlMode.TRACKPAD -> TouchControlMode.DRAG_LOCK
                                TouchControlMode.DRAG_LOCK -> TouchControlMode.DIRECT_TOUCH
                            }
                            viewModel.triggerHaptic(15)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (touchMode == TouchControlMode.DRAG_LOCK) colors.primaryContainer else colors.surface,
                            contentColor = if (touchMode == TouchControlMode.DRAG_LOCK) colors.primary else colors.textPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight()
                            .border(1.dp, if (touchMode == TouchControlMode.DRAG_LOCK) colors.primary.copy(alpha = 0.5f) else colors.border, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = when (touchMode) {
                                TouchControlMode.DIRECT_TOUCH -> Icons.Default.TouchApp
                                TouchControlMode.TRACKPAD -> Icons.Default.Mouse
                                TouchControlMode.DRAG_LOCK -> Icons.Default.Lock
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (touchMode) {
                                TouchControlMode.DIRECT_TOUCH -> "Direct"
                                TouchControlMode.TRACKPAD -> "Pad"
                                TouchControlMode.DRAG_LOCK -> "Drag"
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = { viewModel.onRightClick() },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.card, contentColor = colors.textPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                    ) {
                        Text("Right", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }

        // Invisible IME Bridge + Compact Special Keys Strip for Direct Typing on PC
        FloatingTypingBar(
            viewModel = viewModel,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun QualityChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = DeskLinkTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (isSelected) colors.primary else Color.Transparent,
        modifier = Modifier.height(48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (isSelected) colors.onPrimary else colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
