package com.rokartur.rscode.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.ui.theme.BrandInk
import com.rokartur.rscode.mobile.ui.theme.BrandOrange

/**
 * The RSCode mark: an orange tile, a tilted dark screen and two light keys.
 */
@Composable
fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 108f
        drawRoundRect(
            color = BrandOrange,
            size = this.size,
            cornerRadius = CornerRadius(24f * s, 24f * s)
        )
        rotate(degrees = -13f, pivot = Offset(54f * s, 54f * s)) {
            drawRoundRect(
                color = BrandInk,
                topLeft = Offset(33f * s, 22f * s),
                size = Size(42f * s, 64f * s),
                cornerRadius = CornerRadius(11f * s, 11f * s)
            )
            drawRoundRect(
                color = Color(0xFFFFF9F5),
                topLeft = Offset(45.5f * s, 42f * s),
                size = Size(5.5f * s, 9f * s),
                cornerRadius = CornerRadius(2f * s, 2f * s)
            )
            drawRoundRect(
                color = Color(0xFFFFF9F5),
                topLeft = Offset(57.7f * s, 42f * s),
                size = Size(5.5f * s, 9f * s),
                cornerRadius = CornerRadius(2f * s, 2f * s)
            )
        }
    }
}
