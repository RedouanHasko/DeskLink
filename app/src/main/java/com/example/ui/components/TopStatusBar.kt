package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConnectionState
import com.example.ui.theme.DeskLinkTheme
import com.example.ui.theme.MonoFontFamily

@Composable
fun TopStatusBar(
    connectionState: ConnectionState,
    latencyMs: Long,
    isClipboardMirrorOn: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onConnectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = DeskLinkTheme.colors
    val (statusColor, statusTitle, statusBadge) = when (connectionState) {
        is ConnectionState.Connected -> Triple(
            colors.green,
            connectionState.pcName,
            if (connectionState.port == 0) "BT" else "${latencyMs}ms"
        )
        is ConnectionState.Connecting -> Triple(
            colors.amber,
            "Connecting...",
            ""
        )
        is ConnectionState.DemoMode -> Triple(
            colors.primary,
            "Virtual PC",
            "Demo"
        )
        is ConnectionState.Error -> Triple(
            colors.red,
            "Offline",
            "Tap to fix"
        )
        ConnectionState.Disconnected -> Triple(
            colors.textSecondary,
            "Connect PC",
            ""
        )
    }

    val animatedDotColor by animateColorAsState(statusColor, label = "dot_color")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("top_status_bar"),
        color = colors.background
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal, spacious connection status pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.card,
                border = BorderStroke(
                    1.dp,
                    if (connectionState is ConnectionState.Connected) statusColor.copy(alpha = 0.4f)
                    else colors.border
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onConnectClick() }
                    .testTag("status_connection_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(animatedDotColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (statusBadge.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = statusBadge,
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = statusColor
                        )
                    }
                }
            }

            // Clean 48dp actions: Theme Toggle, Shared Clipboard, & Settings
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("btn_toggle_theme")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                        tint = if (isDarkTheme) colors.amber else colors.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = onOpenClipboard,
                    modifier = Modifier.testTag("btn_open_clipboard")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Shared Clipboard",
                            tint = if (isClipboardMirrorOn) colors.primary else colors.textSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                        if (isClipboardMirrorOn) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(colors.green)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("btn_open_settings")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}
