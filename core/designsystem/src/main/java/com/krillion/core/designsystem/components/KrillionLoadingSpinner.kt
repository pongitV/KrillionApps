package com.krillion.core.designsystem.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val KrillionShrimpOrange = Color(0xFFFF7A22)
private val KrillionShrimpMidOrange = Color(0xFFE6600E)
private val KrillionShrimpDarkOrange = Color(0xFFB33D04)
private val KrillionShrimpHighlight = Color(0xFFFFB56B)
private val KrillionShrimpEye = Color(0xFF16110F)

private data class SomiteSpec(
    val startDeg: Float,
    val endDeg: Float,
    val outerStart: Float,
    val outerEnd: Float,
    val innerStart: Float,
    val innerEnd: Float,
    val fill: Color,
)

/**
 * Standard Krillion loading spinner showing an anatomically faithful curled orange shrimp
 * rotating clockwise inside a low-alpha orange circular ring.
 */
@Composable
fun KrillionLoadingSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    shrimpColor: Color = KrillionShrimpOrange,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "krillion_shrimp_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shrimp_orbit_angle",
    )

    Canvas(modifier = modifier.size(size)) {
        val minDim = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val badgeRadius = minDim * 0.445f
        val unit = minDim * 0.43f

        fun pt(nx: Float, ny: Float): Offset = Offset(
            x = center.x + nx * unit,
            y = center.y + ny * unit,
        )

        val abdomenPivot = pt(-0.06f, 0.03f)
        fun arcPt(deg: Float, radius: Float): Offset {
            val rad = deg * (PI.toFloat() / 180f)
            return Offset(
                x = abdomenPivot.x + cos(rad) * radius * unit,
                y = abdomenPivot.y + sin(rad) * radius * unit,
            )
        }

        // Low-alpha orange circular backdrop and perimeter ring
        drawCircle(
            color = shrimpColor.copy(alpha = 0.09f),
            radius = badgeRadius,
            center = center,
        )
        drawCircle(
            color = shrimpColor.copy(alpha = 0.22f),
            radius = badgeRadius,
            center = center,
            style = Stroke(width = (minDim * 0.024f).coerceAtLeast(1.2f)),
        )

        rotate(degrees = angle, pivot = center) {
            val limbStroke = Stroke(
                width = (minDim * 0.014f).coerceAtLeast(1.0f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            val seamStroke = Stroke(
                width = (minDim * 0.013f).coerceAtLeast(1.0f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )

            // 1. Compact maxillipeds tucked right beneath the mouth / front carapace
            listOf(
                Triple(pt(0.39f, -0.15f), pt(0.51f, -0.07f), pt(0.42f, 0.02f)),
                Triple(pt(0.34f, -0.12f), pt(0.45f, -0.02f), pt(0.37f, 0.06f)),
            ).forEach { (start, joint, tip) ->
                val p = Path().apply {
                    moveTo(start.x, start.y)
                    lineTo(joint.x, joint.y)
                    lineTo(tip.x, tip.y)
                }
                drawPath(p, color = KrillionShrimpDarkOrange, style = limbStroke)
            }

            // 2. Five articulated crustacean walking legs (pereiopods) bending forward
            listOf(
                Triple(pt(0.28f, -0.11f), pt(0.21f, 0.04f), pt(0.35f, 0.12f)),
                Triple(pt(0.20f, -0.11f), pt(0.13f, 0.05f), pt(0.27f, 0.14f)),
                Triple(pt(0.12f, -0.12f), pt(0.05f, 0.05f), pt(0.19f, 0.15f)),
                Triple(pt(0.04f, -0.14f), pt(-0.02f, 0.03f), pt(0.11f, 0.13f)),
                Triple(pt(-0.04f, -0.16f), pt(-0.09f, 0.00f), pt(0.03f, 0.10f)),
            ).forEach { (hip, knee, foot) ->
                val legPath = Path().apply {
                    moveTo(hip.x, hip.y)
                    lineTo(knee.x, knee.y)
                    lineTo(foot.x, foot.y)
                }
                drawPath(legPath, color = KrillionShrimpDarkOrange, style = limbStroke)
            }

            // 3. Five delicate swimmerets (pleopods) along the inner abdominal curve
            val pleopodStroke = Stroke(
                width = (minDim * 0.011f).coerceAtLeast(0.85f),
                cap = StrokeCap.Round,
            )
            listOf(244f, 219f, 191f, 161f, 131f).forEachIndexed { idx, deg ->
                val innerR = 0.21f + idx * 0.022f
                val base = arcPt(deg, innerR - 0.01f)
                val mid = arcPt(deg - 6f, innerR - 0.07f)
                val tip = arcPt(deg - 15f, innerR - 0.11f)
                val p = Path().apply {
                    moveTo(base.x, base.y)
                    quadraticTo(mid.x, mid.y, tip.x, tip.y)
                }
                drawPath(p, color = KrillionShrimpMidOrange, style = pleopodStroke)
            }

            // 4. Layered fanned tail (4 uropod blades + central telson) extending from Somite 6
            val tailTop = arcPt(80f, 0.31f)
            val tailMid = arcPt(80f, 0.35f)
            val tailBottom = arcPt(80f, 0.39f)
            val centerPivot = Offset(
                (tailTop.x + tailBottom.x) * 0.5f,
                (tailTop.y + tailBottom.y) * 0.5f,
            )

            fun fanBlade(
                baseA: Offset,
                baseB: Offset,
                tip: Offset,
                ctrlA: Offset,
                ctrlB: Offset,
            ): Path = Path().apply {
                moveTo(baseA.x, baseA.y)
                quadraticTo(ctrlA.x, ctrlA.y, tip.x, tip.y)
                quadraticTo(ctrlB.x, ctrlB.y, baseB.x, baseB.y)
                close()
            }

            val bladeUpper = fanBlade(
                tailTop,
                centerPivot,
                pt(0.36f, 0.24f),
                pt(0.20f, 0.24f),
                pt(0.22f, 0.33f),
            )
            val bladeUpperMid = fanBlade(
                tailTop,
                tailBottom,
                pt(0.41f, 0.35f),
                pt(0.24f, 0.31f),
                pt(0.23f, 0.40f),
            )
            val bladeLowerMid = fanBlade(
                tailTop,
                tailBottom,
                pt(0.36f, 0.48f),
                pt(0.22f, 0.40f),
                pt(0.18f, 0.49f),
            )
            val bladeLower = fanBlade(
                centerPivot,
                tailBottom,
                pt(0.24f, 0.56f),
                pt(0.15f, 0.46f),
                pt(0.10f, 0.54f),
            )
            val telsonPath = Path().apply {
                moveTo(tailMid.x, tailMid.y - 0.015f * unit)
                lineTo(pt(0.31f, 0.41f).x, pt(0.31f, 0.41f).y)
                lineTo(tailMid.x, tailMid.y + 0.015f * unit)
                close()
            }
            drawPath(bladeUpper, color = shrimpColor)
            drawPath(bladeLower, color = shrimpColor)
            drawPath(bladeUpperMid, color = KrillionShrimpMidOrange)
            drawPath(bladeLowerMid, color = KrillionShrimpMidOrange)
            drawPath(telsonPath, color = KrillionShrimpDarkOrange)

            // 5. Six continuous abdominal somites in biological overlap order (Carapace -> S1 <- S2 -> S3 -> S4 -> S5 -> S6 -> Tail)
            val somites = listOf(
                SomiteSpec(116f, 79f, 0.44f, 0.38f, 0.28f, 0.31f, KrillionShrimpMidOrange), // S6
                SomiteSpec(146f, 113f, 0.50f, 0.44f, 0.26f, 0.28f, shrimpColor),           // S5
                SomiteSpec(176f, 143f, 0.56f, 0.50f, 0.24f, 0.26f, KrillionShrimpMidOrange), // S4
                SomiteSpec(206f, 173f, 0.61f, 0.56f, 0.22f, 0.24f, shrimpColor),           // S3
                SomiteSpec(258f, 230f, 0.61f, 0.61f, 0.20f, 0.20f, shrimpColor),           // S1
                // Broad rounded pleuron on S2 overlapping both S1 and S3 (Caridean shrimp signature)
                SomiteSpec(235f, 202f, 0.615f, 0.615f, 0.155f, 0.175f, KrillionShrimpMidOrange), // S2
            )

            somites.forEach { s ->
                val midDeg = (s.startDeg + s.endDeg) * 0.5f
                val outerMid = (s.outerStart + s.outerEnd) * 0.5f + 0.018f
                val innerMid = (s.innerStart + s.innerEnd) * 0.5f - 0.012f
                val pStartOuter = arcPt(s.startDeg, s.outerStart)
                val pMidOuter = arcPt(midDeg, outerMid)
                val pEndOuter = arcPt(s.endDeg, s.outerEnd)
                val pEndInner = arcPt(s.endDeg - 2f, s.innerEnd)
                val pMidInner = arcPt(midDeg, innerMid)
                val pStartInner = arcPt(s.startDeg, s.innerStart)

                val somitePath = Path().apply {
                    moveTo(pStartOuter.x, pStartOuter.y)
                    quadraticTo(pMidOuter.x, pMidOuter.y, pEndOuter.x, pEndOuter.y)
                    lineTo(pEndInner.x, pEndInner.y)
                    quadraticTo(pMidInner.x, pMidInner.y, pStartInner.x, pStartInner.y)
                    close()
                }
                drawPath(somitePath, color = s.fill)
                drawPath(somitePath, color = KrillionShrimpDarkOrange.copy(alpha = 0.52f), style = seamStroke)
            }

            // 6. Cephalothorax carapace + serrated forward-pointing rostrum
            val rearTop = arcPt(258f, 0.61f)
            val rearMid = arcPt(254f, 0.40f)
            val rearBelly = arcPt(258f, 0.20f)
            val carapacePath = Path().apply {
                moveTo(rearTop.x, rearTop.y)
                quadraticTo(pt(0.06f, -0.57f).x, pt(0.06f, -0.57f).y, pt(0.28f, -0.50f).x, pt(0.28f, -0.50f).y)
                // Rostrum dorsal ridge with crisp shrimp teeth
                lineTo(pt(0.39f, -0.47f).x, pt(0.39f, -0.47f).y)
                lineTo(pt(0.45f, -0.51f).x, pt(0.45f, -0.51f).y)
                lineTo(pt(0.49f, -0.47f).x, pt(0.49f, -0.47f).y)
                lineTo(pt(0.56f, -0.52f).x, pt(0.56f, -0.52f).y)
                lineTo(pt(0.60f, -0.48f).x, pt(0.60f, -0.48f).y)
                lineTo(pt(0.67f, -0.52f).x, pt(0.67f, -0.52f).y)
                lineTo(pt(0.70f, -0.49f).x, pt(0.70f, -0.49f).y)
                lineTo(pt(0.78f, -0.52f).x, pt(0.78f, -0.52f).y) // Rostrum tip
                quadraticTo(pt(0.58f, -0.41f).x, pt(0.58f, -0.41f).y, pt(0.46f, -0.34f).x, pt(0.46f, -0.34f).y)
                lineTo(pt(0.49f, -0.22f).x, pt(0.49f, -0.22f).y) // Cheek spine
                quadraticTo(pt(0.46f, -0.11f).x, pt(0.46f, -0.11f).y, pt(0.31f, -0.10f).x, pt(0.31f, -0.10f).y)
                lineTo(rearBelly.x, rearBelly.y)
                quadraticTo(rearMid.x, rearMid.y, rearTop.x, rearTop.y)
                close()
            }
            drawPath(carapacePath, color = shrimpColor)
            drawPath(carapacePath, color = KrillionShrimpDarkOrange.copy(alpha = 0.55f), style = seamStroke)

            // 7. Carapace dorsal & abdominal highlight + gill groove
            val highlightPath = Path().apply {
                val pHead = pt(0.28f, -0.44f)
                val pCollar = arcPt(254f, 0.54f)
                val pHump = arcPt(195f, 0.52f)
                val pTail = arcPt(138f, 0.42f)
                moveTo(pHead.x, pHead.y)
                quadraticTo(pCollar.x, pCollar.y, pHump.x, pHump.y)
                quadraticTo(arcPt(165f, 0.48f).x, arcPt(165f, 0.48f).y, pTail.x, pTail.y)
            }
            drawPath(
                highlightPath,
                color = KrillionShrimpHighlight.copy(alpha = 0.48f),
                style = Stroke(width = (minDim * 0.018f).coerceAtLeast(1.0f), cap = StrokeCap.Round),
            )

            val gillGroove = Path().apply {
                moveTo(pt(0.28f, -0.31f).x, pt(0.28f, -0.31f).y)
                quadraticTo(pt(0.14f, -0.21f).x, pt(0.14f, -0.21f).y, pt(-0.02f, -0.27f).x, pt(-0.02f, -0.27f).y)
            }
            drawPath(
                gillGroove,
                color = KrillionShrimpDarkOrange.copy(alpha = 0.52f),
                style = seamStroke,
            )

            // 8. Stalked glossy compound eye sitting cleanly in the rostral notch
            val stalkStart = pt(0.43f, -0.33f)
            val eyeCenter = pt(0.55f, -0.37f)
            drawLine(
                color = KrillionShrimpDarkOrange,
                start = stalkStart,
                end = eyeCenter,
                strokeWidth = (minDim * 0.022f).coerceAtLeast(1.4f),
                cap = StrokeCap.Round,
            )
            val eyeRadius = (minDim * 0.029f).coerceAtLeast(1.8f)
            drawCircle(
                color = KrillionShrimpHighlight.copy(alpha = 0.42f),
                radius = eyeRadius * 1.18f,
                center = eyeCenter,
            )
            drawCircle(
                color = KrillionShrimpEye,
                radius = eyeRadius,
                center = eyeCenter,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.94f),
                radius = eyeRadius * 0.34f,
                center = Offset(eyeCenter.x + eyeRadius * 0.28f, eyeCenter.y - eyeRadius * 0.30f),
            )
        }
    }
}
