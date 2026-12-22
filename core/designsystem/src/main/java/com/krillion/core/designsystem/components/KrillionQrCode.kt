package com.krillion.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionQrEncoder

/**
 * Exibe um código QR escaneável em fundo branco com margem silenciosa (quiet zone)
 * garantindo leitura confiável mesmo no tema escuro AMOLED.
 */
@Composable
fun KrillionQrCode(
    data: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
) {
    val matrix = remember(data) {
        runCatching { KrillionQrEncoder.encode(data) }.getOrNull()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(14.dp),
    ) {
        if (matrix != null) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cellSize = this.size.minDimension / matrix.size.toFloat()
                for (y in 0 until matrix.size) {
                    for (x in 0 until matrix.size) {
                        if (matrix.get(x, y)) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(x * cellSize, y * cellSize),
                                size = Size(cellSize + 0.5f, cellSize + 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}
