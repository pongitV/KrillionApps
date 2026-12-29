package com.krillion.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.VerticalAlignCenter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.launcher.R

/**
 * Linha vertical tracejada no centro horizontal da tela exibida quando o widget encaixa no centro.
 */
@Composable
internal fun VerticalCenterSnapGuideLine(
    visible: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            // Halo suave atrás da linha guia
            drawLine(
                color = accentColor.copy(alpha = 0.28f),
                start = Offset(centerX, 0f),
                end = Offset(centerX, size.height),
                strokeWidth = 6.dp.toPx(),
            )
            // Linha tracejada nítida
            drawLine(
                color = accentColor,
                start = Offset(centerX, 0f),
                end = Offset(centerX, size.height),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
            )
        }
    }
}

/**
 * Moldura moderna de redimensionamento de widget com tema claro/escuro, grade interna de terços
 * durante o arrasto, 4 cantos circulares, 4 alças laterais em pílula e indicador de tamanho ao vivo.
 */
@Composable
internal fun WidgetResizeFrameVisual(
    xPx: Int,
    yPx: Int,
    widthDp: Dp,
    heightDp: Dp,
    widthPct: Int,
    heightPct: Int,
    accentColor: Color,
    isActivelyResizing: Boolean,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalKrillionIsDark.current
    val knobSize = 16.dp
    val handleThickness = 6.dp
    val handleLength = 28.dp
    val knobBorderColor = if (isDark) Color(0xFF0E1117) else Color.White
    val contrastRingColor = if (isDark) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.20f)
    val fillTint = accentColor.copy(alpha = if (isDark) 0.11f else 0.13f)
    val badgeBg = if (isDark) Color(0xFF12161F).copy(alpha = 0.92f) else Color(0xFFF8FAFC).copy(alpha = 0.94f)
    val badgeFg = if (isDark) Color.White else Color(0xFF0F172A)

    val cornerKnobModifier = Modifier
        .size(knobSize)
        .clip(CircleShape)
        .background(accentColor)
        .border(2.5.dp, knobBorderColor, CircleShape)

    val horizontalPillModifier = Modifier
        .width(handleLength)
        .height(handleThickness)
        .clip(RoundedCornerShape(999.dp))
        .background(accentColor)
        .border(1.5.dp, knobBorderColor, RoundedCornerShape(999.dp))

    val verticalPillModifier = Modifier
        .width(handleThickness)
        .height(handleLength)
        .clip(RoundedCornerShape(999.dp))
        .background(accentColor)
        .border(1.5.dp, knobBorderColor, RoundedCornerShape(999.dp))

    Box(
        modifier = modifier
            .offset { IntOffset(xPx, yPx) }
            .width(widthDp)
            .height(heightDp)
            .background(fillTint, RoundedCornerShape(16.dp))
            .border(1.dp, contrastRingColor, RoundedCornerShape(16.dp))
            .padding(1.dp)
            .border(2.dp, accentColor, RoundedCornerShape(15.dp)),
    ) {
        if (isActivelyResizing) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                val gridColor = accentColor.copy(alpha = 0.38f)
                for (i in 1..2) {
                    val vx = size.width * (i / 3f)
                    val hy = size.height * (i / 3f)
                    drawLine(gridColor, Offset(vx, 0f), Offset(vx, size.height), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                    drawLine(gridColor, Offset(0f, hy), Offset(size.width, hy), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                }
            }
        }

        // Alças de borda em pílula
        Box(verticalPillModifier.align(Alignment.CenterStart).offset(x = -handleThickness / 2))
        Box(verticalPillModifier.align(Alignment.CenterEnd).offset(x = handleThickness / 2))
        Box(horizontalPillModifier.align(Alignment.TopCenter).offset(y = -handleThickness / 2))
        Box(horizontalPillModifier.align(Alignment.BottomCenter).offset(y = handleThickness / 2))

        // Cantos circulares
        Box(cornerKnobModifier.align(Alignment.TopStart).offset(x = -knobSize / 2, y = -knobSize / 2))
        Box(cornerKnobModifier.align(Alignment.TopEnd).offset(x = knobSize / 2, y = -knobSize / 2))
        Box(cornerKnobModifier.align(Alignment.BottomStart).offset(x = -knobSize / 2, y = knobSize / 2))
        Box(cornerKnobModifier.align(Alignment.BottomEnd).offset(x = knobSize / 2, y = knobSize / 2))

        // Dimensão ao vivo durante o redimensionamento
        if (isActivelyResizing) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeBg,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
            ) {
                Text(
                    text = "$widthPct% × $heightPct%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}

/**
 * Barra flutuante organizada que acompanha o tema atual durante a edição de tamanho/posição de widget.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WidgetResizeToolbarPopup(
    zLayer: Int,
    snapToCenter: Boolean,
    showGridToggle: Boolean,
    followsGrid: Boolean,
    accentColor: Color,
    onToggleSnapToCenter: () -> Unit,
    onToggleFollowGrid: () -> Unit,
    onStepZLayer: (Int) -> Unit,
    onCenterNow: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalKrillionIsDark.current
    val surfaceBg = if (isDark) Color(0xFF12161F).copy(alpha = 0.94f) else Color(0xFFF8FAFC).copy(alpha = 0.96f)
    val contentFg = if (isDark) Color.White else Color(0xFF0F172A)
    val subtleBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = surfaceBg,
        contentColor = contentFg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth(0.94f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AspectRatio,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = appString(R.string.hint_resize_widget),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = contentFg,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = resolveAutoContentColor(accentColor),
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp),
                ) {
                    Text(
                        text = appString(R.string.btn_done_reorder),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Alternar Snap ao centro vertical
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (snapToCenter) accentColor.copy(alpha = 0.22f) else subtleBg,
                    border = BorderStroke(1.dp, if (snapToCenter) accentColor else borderColor),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleSnapToCenter),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerticalAlignCenter,
                            contentDescription = null,
                            tint = if (snapToCenter) accentColor else contentFg.copy(alpha = 0.78f),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = appString(R.string.snap_center_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (snapToCenter) accentColor else contentFg,
                        )
                    }
                }

                // Alinhar ao centro imediatamente
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = subtleBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onCenterNow),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FormatAlignCenter,
                            contentDescription = null,
                            tint = contentFg.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = appString(R.string.btn_center_widget),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = contentFg,
                        )
                    }
                }

                if (showGridToggle) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (followsGrid) accentColor.copy(alpha = 0.16f) else subtleBg,
                        border = BorderStroke(1.dp, if (followsGrid) accentColor.copy(alpha = 0.7f) else borderColor),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onToggleFollowGrid),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GridOn,
                                contentDescription = null,
                                tint = if (followsGrid) accentColor else contentFg.copy(alpha = 0.78f),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = appString(if (followsGrid) R.string.mode_follow_grid else R.string.mode_free_place),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = contentFg,
                            )
                        }
                    }
                }

                // Controle compacto de camada Z
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = subtleBg,
                    border = BorderStroke(1.dp, borderColor),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        IconButton(
                            onClick = { onStepZLayer(-1) },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = null, tint = contentFg, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = "Z $zLayer",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentFg,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        IconButton(
                            onClick = { onStepZLayer(1) },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = contentFg, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
