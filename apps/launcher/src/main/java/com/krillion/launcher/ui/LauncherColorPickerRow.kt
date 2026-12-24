package com.krillion.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.R
import com.krillion.launcher.model.LauncherColorUtils

private val QUICK_COLOR_SWATCHES = listOf(
    "#000000", "#121212", "#263238", "#FFFFFF",
    "#FF6D1A", "#E53935", "#EC407A", "#8E24AA",
    "#3949AB", "#1E88E5", "#00897B", "#43A047",
)

fun resolveHexColor(hex: String, fallback: Color): Color {
    val rgb = LauncherColorUtils.parseHexRgb(hex) ?: return fallback
    return Color(red = rgb.first / 255f, green = rgb.second / 255f, blue = rgb.third / 255f)
}

fun resolveAutoContentColor(bgColor: Color): Color {
    val r = (bgColor.red * 255f).toInt().coerceIn(0, 255)
    val g = (bgColor.green * 255f).toInt().coerceIn(0, 255)
    val b = (bgColor.blue * 255f).toInt().coerceIn(0, 255)
    return if (LauncherColorUtils.isDarkRgb(r, g, b)) Color.White else Color.Black
}

private fun colorToHexRgb(color: Color): String {
    val argb = color.toArgb()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return LauncherColorUtils.toHexRgb(r, g, b)
}

/**
 * Seletor de cor completo estilo Nova Launcher com entrada direta HEX, RGB (0..255), paleta rápida e padrão do tema.
 */
@Composable
fun LauncherColorPickerRow(
    label: String,
    hexValue: String,
    previewColor: Color,
    onSelectHex: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val displayText = hexValue.ifBlank { appString(R.string.color_theme_default) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { open = true }
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = if (hexValue.isNotBlank()) FontFamily.Monospace else FontFamily.Default,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(previewColor)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
    }

    if (open) {
        val initialHex = remember(hexValue, previewColor) {
            LauncherColorUtils.normalizeHex(hexValue) ?: colorToHexRgb(previewColor)
        }
        val initialRgb = remember(initialHex) {
            LauncherColorUtils.parseHexRgb(initialHex) ?: Triple(0, 0, 0)
        }
        var hexInput by remember(initialHex) { mutableStateOf(initialHex) }
        var rInput by remember(initialRgb) { mutableStateOf(initialRgb.first.toString()) }
        var gInput by remember(initialRgb) { mutableStateOf(initialRgb.second.toString()) }
        var bInput by remember(initialRgb) { mutableStateOf(initialRgb.third.toString()) }

        val liveColor = resolveHexColor(hexInput, previewColor)
        val liveHexLabel = LauncherColorUtils.normalizeHex(hexInput) ?: colorToHexRgb(liveColor)

        fun applyRgb(r: Int, g: Int, b: Int) {
            val hex = LauncherColorUtils.toHexRgb(r, g, b)
            hexInput = hex
        }

        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = liveColor,
                        contentColor = resolveAutoContentColor(liveColor),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = liveHexLabel,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val sanitized = raw.trim().take(7)
                            hexInput = sanitized
                            LauncherColorUtils.parseHexRgb(sanitized)?.let { (r, g, b) ->
                                rInput = r.toString()
                                gInput = g.toString()
                                bInput = b.toString()
                            }
                        },
                        label = { Text(appString(R.string.label_color_hex)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KrillionDirectNumberInput(
                            value = rInput,
                            onValueChange = { raw ->
                                rInput = raw.filter(Char::isDigit).take(3)
                                val r = (rInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                val g = (gInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                val b = (bInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                applyRgb(r, g, b)
                            },
                            label = "R",
                            suffix = "",
                            modifier = Modifier.weight(1f),
                        )
                        KrillionDirectNumberInput(
                            value = gInput,
                            onValueChange = { raw ->
                                gInput = raw.filter(Char::isDigit).take(3)
                                val r = (rInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                val g = (gInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                val b = (bInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                applyRgb(r, g, b)
                            },
                            label = "G",
                            suffix = "",
                            modifier = Modifier.weight(1f),
                        )
                        KrillionDirectNumberInput(
                            value = bInput,
                            onValueChange = { raw ->
                                bInput = raw.filter(Char::isDigit).take(3)
                                val r = (rInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                val g = (gInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                val b = (bInput.toIntOrNull() ?: 0).coerceIn(0, 255)
                                applyRgb(r, g, b)
                            },
                            label = "B",
                            suffix = "",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        QUICK_COLOR_SWATCHES.forEach { swatchHex ->
                            val swatchColor = resolveHexColor(swatchHex, Color.Black)
                            val isSelected = LauncherColorUtils.normalizeHex(hexInput) == swatchHex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = swatchHex }
                                    .clickable {
                                        hexInput = swatchHex
                                        LauncherColorUtils.parseHexRgb(swatchHex)?.let { (r, g, b) ->
                                            rInput = r.toString()
                                            gInput = g.toString()
                                            bInput = b.toString()
                                        }
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        ),
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            onSelectHex("")
                            open = false
                        },
                        modifier = Modifier.align(Alignment.Start),
                    ) {
                        Text(appString(R.string.btn_use_theme_default))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val normalized = LauncherColorUtils.normalizeHex(hexInput) ?: ""
                        onSelectHex(normalized)
                        open = false
                    },
                ) {
                    Text(appString(DesignR.string.krillion_btn_save))
                }
            },
        )
    }
}
