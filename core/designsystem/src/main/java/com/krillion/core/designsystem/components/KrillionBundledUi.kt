package com.krillion.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.theme.LocalKrillionSuiteAppearance
import kotlinx.coroutines.launch

/**
 * Cápsula tonal em squircle com borda sutil para ícones de seções, listas e configurações (estilo Bundled).
 */
@Composable
fun KrillionIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = 0.14f),
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = RoundedCornerShape(14.dp),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor)
            .border(BorderStroke(1.dp, tint.copy(alpha = 0.25f)), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Micro-compressão tátil com mola ao pressionar cards e itens clicáveis sem consumir eventos.
 */
fun Modifier.krillionPressScale(
    pressedScale: Float = 0.982f,
    enabled: Boolean = true,
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    if (!enabled || reducedMotion) return@composed this
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    this
        .pointerInput(enabled, pressedScale) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val isPressed = event.changes.any { it.pressed }
                    val target = if (isPressed) pressedScale else 1f
                    if (scale.targetValue != target) {
                        scope.launch {
                            scale.animateTo(
                                targetValue = target,
                                animationSpec = if (isPressed) {
                                    tween(durationMillis = 85, easing = FastOutSlowInEasing)
                                } else {
                                    spring(dampingRatio = 0.65f, stiffness = 520f)
                                },
                            )
                        }
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
}

/**
 * Card estrutural estilo BundledUI sobre preto AMOLED puro com superfície obsidiana (`#121216`),
 * borda fina (`1dp`), faixa vertical lateral opcional desenhada via `drawWithContent` (zero
 * `IntrinsicSize.Min` em listas `Lazy*`), destaque de seleção e resposta elástica ao toque.
 */
@Composable
fun KrillionBundledCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    accentStripeColor: Color? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: Shape = RoundedCornerShape(LocalKrillionSuiteAppearance.current.cardCornerRadiusDp.dp),
    contentPadding: PaddingValues = PaddingValues(contentSpace(16.dp)),
    content: @Composable ColumnScope.() -> Unit,
) {
    val suiteAppearance = LocalKrillionSuiteAppearance.current
    val effectiveStripeColor = if (suiteAppearance.showCardAccentStripe) accentStripeColor else null
    val borderColor = if (selected) {
        accentColor.copy(alpha = 0.7f)
    } else if (effectiveStripeColor != null) {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.95f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f)
    }
    val borderWidth = if (selected) 1.5.dp else 1.dp
    val layoutDirection = LocalLayoutDirection.current
    val resolvedPadding = if (effectiveStripeColor != null) {
        PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection) + 8.dp,
            top = contentPadding.calculateTopPadding(),
            end = contentPadding.calculateEndPadding(layoutDirection),
            bottom = contentPadding.calculateBottomPadding(),
        )
    } else {
        contentPadding
    }
    val stripeModifier = if (effectiveStripeColor != null) {
        Modifier.drawWithContent {
            drawContent()
            val stripeW = 3.5.dp.toPx()
            val insetX = 6.dp.toPx()
            val insetY = 12.dp.toPx().coerceAtMost(size.height * 0.22f)
            val barH = (size.height - insetY * 2f).coerceAtLeast(stripeW)
            drawRoundRect(
                color = effectiveStripeColor,
                topLeft = Offset(insetX, insetY),
                size = Size(stripeW, barH),
                cornerRadius = CornerRadius(stripeW / 2f, stripeW / 2f),
            )
        }
    } else {
        Modifier
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(borderWidth, borderColor),
            modifier = modifier
                .fillMaxWidth()
                .krillionPressScale(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(stripeModifier)
                    .padding(resolvedPadding),
                content = content,
            )
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(borderWidth, borderColor),
            modifier = modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(stripeModifier)
                    .padding(resolvedPadding),
                content = content,
            )
        }
    }
}

/**
 * Standardized floating action button matching the circular expandable search FAB.
 */
@Composable
fun KrillionPrimaryFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = if (containerColor.luminance() < 0.5f) Color.White else Color.Black,
) {
    val iconOnly = label.isNullOrBlank()
    Surface(
        onClick = onClick,
        shape = if (iconOnly) CircleShape else RoundedCornerShape(28.dp),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 8.dp,
        modifier = modifier
            .then(
                if (iconOnly) {
                    Modifier.size(56.dp)
                } else {
                    Modifier.heightIn(min = 56.dp)
                },
            )
            .krillionMagneticPress(maxPullDp = 4.dp),
    ) {
        if (iconOnly) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = contentSpace(14.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Seção recolhível com animação elástica de tamanho e rotação fluida do chevron.
 */
@Composable
fun KrillionExpandableSection(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val chevronRotation = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "expand_section_chevron",
    )

    KrillionBundledCard(
        modifier = modifier.animateContentSize(
            animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.82f, stiffness = 400f),
        ),
        accentColor = accentColor,
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = 16.dp, vertical = contentSpace(14.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                KrillionIconBadge(
                    icon = icon,
                    tint = accentColor,
                    size = 36.dp,
                    iconSize = 19.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer { rotationZ = chevronRotation.value },
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(180, easing = FastOutSlowInEasing)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        }
    }
}

/**
 * Transição suave entre abas e tela de Configurações (`fade + scale` sutil), respeitando movimento reduzido.
 */
@Composable
fun <T> KrillionTabTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    label: String = "krillion_tab_transition",
    content: @Composable (T) -> Unit,
) {
    val stateHolder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    val reducedMotion = rememberReducedMotion()
    val fadeInSpec = krillionTween<Float>(160, easing = FastOutSlowInEasing)
    val fadeOutSpec = krillionTween<Float>(100)
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            if (reducedMotion) {
                androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
            } else {
                fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec)
            }.using(null)
        },
        label = label,
    ) { state ->
        // As abas são enums. A tela de configurações usa o estado nulo.
        val key = (state as? Enum<*>)?.name ?: state?.toString() ?: "_settings"
        stateHolder.SaveableStateProvider(key) { content(state) }
    }
}

/**
 * Wrapper de gestos laterais não destrutivo com retorno elástico, háptico e ícone animado.
 * Ideal para fixar, concluir ou abrir confirmação de exclusão sem apagar o card abruptamente.
 */
@Composable
fun KrillionSwipeCard(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSwipeStartToEnd: (() -> Unit)? = null,
    onSwipeEndToStart: (() -> Unit)? = null,
    startToEndIcon: ImageVector? = null,
    endToStartIcon: ImageVector? = null,
    startToEndColor: Color = MaterialTheme.colorScheme.primaryContainer,
    endToStartColor: Color = MaterialTheme.colorScheme.errorContainer,
    startToEndIconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    endToStartIconTint: Color = MaterialTheme.colorScheme.onErrorContainer,
    shape: Shape = RoundedCornerShape(KrillionTokens.CardRadius),
    content: @Composable () -> Unit,
) {
    if (!enabled || (onSwipeStartToEnd == null && onSwipeEndToStart == null)) {
        content()
        return
    }
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (onSwipeStartToEnd != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwipeStartToEnd()
                    }
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (onSwipeEndToStart != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwipeEndToStart()
                    }
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.28f },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = onSwipeStartToEnd != null,
        enableDismissFromEndToStart = onSwipeEndToStart != null,
        modifier = modifier.clip(shape),
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val progress = dismissState.progress
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> startToEndColor
                SwipeToDismissBoxValue.EndToStart -> endToStartColor
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val align = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                SwipeToDismissBoxValue.Settled -> Alignment.Center
            }
            val icon = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> startToEndIcon
                SwipeToDismissBoxValue.EndToStart -> endToStartIcon
                SwipeToDismissBoxValue.Settled -> null
            }
            val iconTint = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> startToEndIconTint
                SwipeToDismissBoxValue.EndToStart -> endToStartIconTint
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val iconScale = KrillionMotionMath.swipeIconScale(progress)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor, shape)
                    .padding(horizontal = 22.dp),
                contentAlignment = align,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                }
            }
        },
        content = { content() },
    )
}
