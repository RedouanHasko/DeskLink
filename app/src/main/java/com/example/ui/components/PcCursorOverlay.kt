package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.network.PcCursorState

/**
 * Draws a vector-sharp mirror of the real Windows PC cursor at its exact screen coordinates,
 * matching the real cursor shape (arrow, I-beam text cursor, hand pointer, crosshair, resize arrows, etc.).
 */
@Composable
fun PcCursorOverlay(
    cursor: PcCursorState,
    cursorScreenPosition: Offset,
    showClickPulse: Boolean,
    modifier: Modifier = Modifier
) {
    if (!cursor.visible) return

    val accent = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.fillMaxSize()) {
        val pos = cursorScreenPosition
        val s = 1.05.dp.toPx()

        if (showClickPulse) {
            drawCircle(
                color = accent.copy(alpha = 0.28f),
                radius = 18.dp.toPx(),
                center = pos
            )
            drawCircle(
                color = accent.copy(alpha = 0.85f),
                radius = 12.dp.toPx(),
                center = pos,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        when (cursor.shape) {
            "ibeam" -> drawIBeamCursor(pos, s)
            "hand" -> drawHandCursor(pos, s, accent)
            "cross" -> drawCrossCursor(pos, s)
            "size_we" -> drawDoubleArrow(pos, s, horizontal = true)
            "size_ns" -> drawDoubleArrow(pos, s, horizontal = false)
            "size_nwse" -> drawDiagonalArrow(pos, s, nwse = true)
            "size_nesw" -> drawDiagonalArrow(pos, s, nwse = false)
            "size_all" -> {
                drawDoubleArrow(pos, s, horizontal = true)
                drawDoubleArrow(pos, s, horizontal = false)
            }
            "no" -> drawNoCursor(pos, s)
            "wait" -> drawWaitCursor(pos, s, accent)
            "appstarting" -> {
                drawArrowCursor(pos, s)
                drawCircle(
                    color = Color(0xFF0F172A),
                    radius = 5.5f * s,
                    center = Offset(pos.x + 15f * s, pos.y + 11f * s)
                )
                drawCircle(
                    color = accent,
                    radius = 3.8f * s,
                    center = Offset(pos.x + 15f * s, pos.y + 11f * s),
                    style = Stroke(width = 1.6f * s)
                )
            }
            else -> drawArrowCursor(pos, s)
        }
    }
}

private fun DrawScope.drawArrowCursor(pos: Offset, s: Float) {
    // Classic Windows pointer with hotspot at exact tip (pos.x, pos.y)
    val path = Path().apply {
        moveTo(pos.x, pos.y)
        lineTo(pos.x, pos.y + 20f * s)
        lineTo(pos.x + 5.2f * s, pos.y + 15.2f * s)
        lineTo(pos.x + 8.6f * s, pos.y + 22.2f * s)
        lineTo(pos.x + 11.4f * s, pos.y + 20.8f * s)
        lineTo(pos.x + 8.1f * s, pos.y + 14.1f * s)
        lineTo(pos.x + 14.2f * s, pos.y + 14.1f * s)
        close()
    }
    // Subtle drop shadow for depth on bright backgrounds
    val shadowPath = Path().apply {
        addPath(path, Offset(1.2f * s, 1.5f * s))
    }
    drawPath(shadowPath, color = Color.Black.copy(alpha = 0.35f))
    drawPath(path, color = Color.White)
    drawPath(
        path,
        color = Color(0xFF0B1120),
        style = Stroke(width = 1.5f * s, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawIBeamCursor(pos: Offset, s: Float) {
    val halfH = 11f * s
    val capW = 4.2f * s
    val outline = Color(0xFF0B1120)
    val fg = Color.White

    // Dark outline pass
    val strokeOut = 4.0f * s
    drawLine(outline, Offset(pos.x, pos.y - halfH), Offset(pos.x, pos.y + halfH), strokeWidth = strokeOut, cap = StrokeCap.Round)
    drawLine(outline, Offset(pos.x - capW, pos.y - halfH), Offset(pos.x + capW, pos.y - halfH), strokeWidth = strokeOut, cap = StrokeCap.Round)
    drawLine(outline, Offset(pos.x - capW, pos.y + halfH), Offset(pos.x + capW, pos.y + halfH), strokeWidth = strokeOut, cap = StrokeCap.Round)

    // Crisp white inner I-beam
    val strokeIn = 1.8f * s
    drawLine(fg, Offset(pos.x, pos.y - halfH), Offset(pos.x, pos.y + halfH), strokeWidth = strokeIn, cap = StrokeCap.Round)
    drawLine(fg, Offset(pos.x - capW, pos.y - halfH), Offset(pos.x + capW, pos.y - halfH), strokeWidth = strokeIn, cap = StrokeCap.Round)
    drawLine(fg, Offset(pos.x - capW, pos.y + halfH), Offset(pos.x + capW, pos.y + halfH), strokeWidth = strokeIn, cap = StrokeCap.Round)
}

private fun DrawScope.drawHandCursor(pos: Offset, s: Float, accent: Color) {
    // Clean pointing finger silhouette with hotspot at fingertip (pos.x, pos.y)
    val path = Path().apply {
        moveTo(pos.x, pos.y)
        lineTo(pos.x - 1.6f * s, pos.y + 11.5f * s)
        lineTo(pos.x - 4.8f * s, pos.y + 9.2f * s)
        lineTo(pos.x - 6.8f * s, pos.y + 11.0f * s)
        lineTo(pos.x - 1.2f * s, pos.y + 18.8f * s)
        lineTo(pos.x + 8.6f * s, pos.y + 18.8f * s)
        lineTo(pos.x + 10.6f * s, pos.y + 11.0f * s)
        lineTo(pos.x + 9.2f * s, pos.y + 8.2f * s)
        lineTo(pos.x + 2.8f * s, pos.y + 7.2f * s)
        lineTo(pos.x + 2.8f * s, pos.y + 1.4f * s)
        close()
    }
    drawPath(path, color = Color.White)
    drawPath(
        path,
        color = Color(0xFF0B1120),
        style = Stroke(width = 1.5f * s, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
    // Highlight dot at exact clickable fingertip
    drawCircle(color = accent, radius = 1.6f * s, center = pos)
}

private fun DrawScope.drawCrossCursor(pos: Offset, s: Float) {
    val len = 10f * s
    val outline = Color(0xFF0B1120)
    drawLine(outline, Offset(pos.x - len, pos.y), Offset(pos.x + len, pos.y), strokeWidth = 3.8f * s, cap = StrokeCap.Round)
    drawLine(outline, Offset(pos.x, pos.y - len), Offset(pos.x, pos.y + len), strokeWidth = 3.8f * s, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(pos.x - len, pos.y), Offset(pos.x + len, pos.y), strokeWidth = 1.6f * s, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(pos.x, pos.y - len), Offset(pos.x, pos.y + len), strokeWidth = 1.6f * s, cap = StrokeCap.Round)
}

private fun DrawScope.drawDoubleArrow(pos: Offset, s: Float, horizontal: Boolean) {
    val half = 11f * s
    val head = 4.2f * s
    val outline = Color(0xFF0B1120)
    val fg = Color.White

    if (horizontal) {
        drawLine(outline, Offset(pos.x - half, pos.y), Offset(pos.x + half, pos.y), strokeWidth = 3.8f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x - half, pos.y), Offset(pos.x + half, pos.y), strokeWidth = 1.6f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x - half, pos.y), Offset(pos.x - half + head, pos.y - head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x - half, pos.y), Offset(pos.x - half + head, pos.y + head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x + half, pos.y), Offset(pos.x + half - head, pos.y - head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x + half, pos.y), Offset(pos.x + half - head, pos.y + head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x - half, pos.y), Offset(pos.x - half + head, pos.y - head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x - half, pos.y), Offset(pos.x - half + head, pos.y + head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x + half, pos.y), Offset(pos.x + half - head, pos.y - head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x + half, pos.y), Offset(pos.x + half - head, pos.y + head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
    } else {
        drawLine(outline, Offset(pos.x, pos.y - half), Offset(pos.x, pos.y + half), strokeWidth = 3.8f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x, pos.y - half), Offset(pos.x, pos.y + half), strokeWidth = 1.6f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x, pos.y - half), Offset(pos.x - head, pos.y - half + head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x, pos.y - half), Offset(pos.x + head, pos.y - half + head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x, pos.y + half), Offset(pos.x - head, pos.y + half - head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(outline, Offset(pos.x, pos.y + half), Offset(pos.x + head, pos.y + half - head), strokeWidth = 3.4f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x, pos.y - half), Offset(pos.x - head, pos.y - half + head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x, pos.y - half), Offset(pos.x + head, pos.y - half + head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x, pos.y + half), Offset(pos.x - head, pos.y + half - head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
        drawLine(fg, Offset(pos.x, pos.y + half), Offset(pos.x + head, pos.y + half - head), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawDiagonalArrow(pos: Offset, s: Float, nwse: Boolean) {
    val d = 8f * s
    val sign = if (nwse) 1f else -1f
    val a = Offset(pos.x - d, pos.y - d * sign)
    val b = Offset(pos.x + d, pos.y + d * sign)
    drawLine(Color(0xFF0B1120), a, b, strokeWidth = 3.8f * s, cap = StrokeCap.Round)
    drawLine(Color.White, a, b, strokeWidth = 1.6f * s, cap = StrokeCap.Round)
    drawCircle(color = Color(0xFF0B1120), radius = 3.2f * s, center = a)
    drawCircle(color = Color.White, radius = 1.8f * s, center = a)
    drawCircle(color = Color(0xFF0B1120), radius = 3.2f * s, center = b)
    drawCircle(color = Color.White, radius = 1.8f * s, center = b)
}

private fun DrawScope.drawNoCursor(pos: Offset, s: Float) {
    val r = 9f * s
    drawCircle(Color(0xFF0B1120), radius = r, center = pos, style = Stroke(width = 3.6f * s))
    drawCircle(Color(0xFFFF5252), radius = r, center = pos, style = Stroke(width = 1.8f * s))
    val d = r * 0.7f
    drawLine(Color(0xFFFF5252), Offset(pos.x - d, pos.y - d), Offset(pos.x + d, pos.y + d), strokeWidth = 1.8f * s)
}

private fun DrawScope.drawWaitCursor(pos: Offset, s: Float, accent: Color) {
    val r = 8.5f * s
    drawCircle(Color(0xFF0B1120).copy(alpha = 0.85f), radius = r, center = pos)
    drawCircle(accent, radius = r - 1.5f * s, center = pos, style = Stroke(width = 2.2f * s))
}
