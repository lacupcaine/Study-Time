package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AuroraLavender
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.AuroraPeach
import com.example.ui.theme.AuroraRose
import com.example.ui.theme.AuroraSky
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.FrostedBorderLight
import com.example.ui.theme.FrostedBorderSubtle
import com.example.ui.theme.FrostedSurfaceDark
import com.example.ui.theme.FrostedSurfaceLight
import com.example.ui.theme.FrostedSurfaceStrong
import com.example.ui.theme.FrostedSurfaceSubtle
import com.example.ui.theme.GlassShadowMint
import com.example.ui.theme.GlassShadowPink
import com.example.ui.theme.GlassShadowViolet
import com.example.ui.theme.InkForest
import com.example.ui.theme.LiquidPink
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PastelBlushPink
import com.example.ui.theme.SoftSageMist
import com.example.ui.theme.TimerDeepCobalt
import com.example.ui.theme.TimerElectricCyan
import com.example.ui.theme.TimerGlowSky
import com.example.ui.theme.TimerRoyalBlue
import com.example.ui.theme.WarmIvoryCream

/**
 * Luminous pastel aurora liquid-glass backdrop with drifting emerald, sky,
 * lavender, blush-rose, and sunlit cream orbs so every translucent glass pane
 * reveals real depth and refraction behind it.
 */
@Composable
fun BotanicalGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "backdropGlow")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )
    val driftAlt by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(14500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftAlt"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        SoftSageMist,
                        WarmIvoryCream,
                        Color(0xFFEDE7FB),
                        PastelBlushPink.copy(alpha = 0.88f)
                    )
                )
            )
            .drawBehind {
                // Top-left luminous mint orb
                val mintCenter = Offset(size.width * (0.14f + 0.14f * drift), size.height * (0.10f + 0.05f * driftAlt))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraMint.copy(alpha = 0.62f), Color.Transparent),
                        center = mintCenter,
                        radius = size.maxDimension * 0.44f
                    ),
                    radius = size.maxDimension * 0.44f,
                    center = mintCenter
                )
                // Top-right soft sky-cyan orb
                val skyCenter = Offset(size.width * (0.86f - 0.10f * driftAlt), size.height * (0.18f + 0.08f * drift))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraSky.copy(alpha = 0.56f), Color.Transparent),
                        center = skyCenter,
                        radius = size.maxDimension * 0.42f
                    ),
                    radius = size.maxDimension * 0.42f,
                    center = skyCenter
                )
                // Mid-left dreamy lavender orb
                val lavCenter = Offset(size.width * (0.10f + 0.12f * driftAlt), size.height * (0.52f - 0.06f * drift))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraLavender.copy(alpha = 0.58f), Color.Transparent),
                        center = lavCenter,
                        radius = size.maxDimension * 0.46f
                    ),
                    radius = size.maxDimension * 0.46f,
                    center = lavCenter
                )
                // Bottom-right blush rose orb
                val roseCenter = Offset(size.width * (0.86f - 0.12f * drift), size.height * (0.78f - 0.06f * driftAlt))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraRose.copy(alpha = 0.56f), Color.Transparent),
                        center = roseCenter,
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = roseCenter
                )
                // Bottom-left sunlit peach accent orb
                val peachCenter = Offset(size.width * (0.28f + 0.08f * drift), size.height * 0.92f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AuroraPeach.copy(alpha = 0.46f), Color.Transparent),
                        center = peachCenter,
                        radius = size.maxDimension * 0.36f
                    ),
                    radius = size.maxDimension * 0.36f,
                    center = peachCenter
                )
            },
        content = content
    )
}

/**
 * True multi-stop frosted liquid-glass panel with specular top-left highlight,
 * inner glass sheen, prism rim border, and delicate colored ambient shadow.
 */
@Composable
fun FrostedGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tintColor: Color = FrostedSurfaceLight,
    accentBorderColor: Color = FrostedBorderSubtle,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    elevation: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val topAlpha = (tintColor.alpha + 0.14f).coerceAtMost(0.92f)
    val midAlpha = tintColor.alpha.coerceIn(0.14f, 0.85f)
    val botAlpha = (tintColor.alpha - 0.06f).coerceAtLeast(0.16f)

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = GlassShadowViolet,
                spotColor = GlassShadowMint
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        tintColor.copy(alpha = topAlpha),
                        tintColor.copy(alpha = midAlpha),
                        tintColor.copy(alpha = botAlpha)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(700f, 700f)
                )
            )
            .drawWithContent {
                drawContent()
                // Subtle diagonal specular gloss along upper pane
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.42f
                    )
                )
            }
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.94f),
                        accentBorderColor,
                        Color.White.copy(alpha = 0.48f)
                    )
                ),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Lightweight inner frosted glass tile for nested cards, stat badges, and list wells.
 */
@Composable
fun GlassSubCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tintColor: Color = FrostedSurfaceSubtle,
    borderColor: Color = FrostedBorderSubtle,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val baseModifier = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    tintColor.copy(alpha = (tintColor.alpha + 0.14f).coerceAtMost(0.88f)),
                    tintColor
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.85f),
                    borderColor
                )
            ),
            shape = shape
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = baseModifier) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Liquid glass primary CTA button with luminous purple-pink gradient,
 * frosted inner specular rim, soft backlit aura, and spring press feel.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    gradientColors: List<Color> = listOf(LiquidPurple, LiquidViolet, LiquidPink),
    glowColor: Color = LiquidPink,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "btnScale"
    )
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .heightIn(min = 50.dp)
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.42f), Color.Transparent),
                            center = center,
                            radius = size.maxDimension * 0.72f
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = glowColor.copy(alpha = 0.45f),
                spotColor = LiquidPurple.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = if (enabled) {
                        gradientColors.map { it.copy(alpha = 0.90f) }
                    } else {
                        listOf(Color(0x8894A3B8), Color(0x77CBD5E1))
                    }
                )
            )
            .drawWithContent {
                drawContent()
                // Upper liquid sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.50f
                    )
                )
            }
            .border(
                width = 1.3.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        LiquidRose.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.28f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Secondary frosted liquid-glass pill button for calm actions.
 */
@Composable
fun FrostedPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = FrostedSurfaceStrong,
    borderColor: Color = FrostedBorderLight,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp),
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = tint.copy(alpha = if (enabled) tint.alpha else 0.28f),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    borderColor,
                    Color.White.copy(alpha = 0.45f)
                )
            )
        ),
        shadowElevation = if (enabled) 5.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Frosted glass pill chip replacing opaque default Material FilterChip.
 * Enforces a minimum 48.dp touch target cleanly while looking sleek and airy.
 */
@Composable
fun GlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = BotanicalEmerald,
    darkSurface: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            darkSurface && selected -> Color.White.copy(alpha = 0.92f)
            darkSurface -> FrostedSurfaceDark
            selected -> accentColor.copy(alpha = 0.22f)
            else -> FrostedSurfaceLight
        },
        animationSpec = tween(220),
        label = "chipBg"
    )
    val borderColor = when {
        darkSurface && selected -> Color.White
        darkSurface -> Color.White.copy(alpha = 0.36f)
        selected -> accentColor.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.85f)
    }
    val textColor = when {
        darkSurface && selected -> Color(0xFF0F2B6B)
        darkSurface -> Color.White
        selected -> DeepForestGreen
        else -> MutedSlate
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(
                width = if (selected) 1.3.dp else 1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.92f), borderColor)
                ),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Frosted glass segmented pill switcher for 2–3 concise views/modes.
 */
@Composable
fun <T> GlassSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    darkSurface: Boolean = false,
    tagPrefix: String = "seg"
) {
    val trackBg = if (darkSurface) Color.White.copy(alpha = 0.14f) else FrostedSurfaceSubtle
    val trackBorder = if (darkSurface) Color.White.copy(alpha = 0.30f) else FrostedBorderLight
    val activeBg = if (darkSurface) Color.White.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.86f)
    val activeText = if (darkSurface) Color(0xFF0F2B6B) else DeepForestGreen
    val inactiveText = if (darkSurface) Color.White.copy(alpha = 0.88f) else MutedSlate

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(trackBg)
            .border(1.dp, trackBorder, RoundedCornerShape(50))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (value, label) ->
            val isActive = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isActive) activeBg else Color.Transparent)
                    .then(
                        if (isActive) {
                            Modifier.border(
                                width = 1.dp,
                                color = Color.White,
                                shape = RoundedCornerShape(50)
                            )
                        } else Modifier
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isActive) activeText else inactiveText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Circular frosted glass icon button guaranteeing 48.dp touch target.
 */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = FrostedSurfaceStrong,
    borderColor: Color = FrostedBorderLight,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(tint)
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.92f), borderColor)
                ),
                shape = CircleShape
            )
    ) {
        content()
    }
}

/**
 * Full-app frosted glass dialog container replacing opaque Material AlertDialog.
 */
@Composable
fun GlassDialogContainer(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x880B1A16))
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedGlassPanel(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(30.dp),
                tintColor = Color(0xCCFFFFFF),
                elevation = 20.dp,
                contentPadding = PaddingValues(22.dp),
                content = content
            )
        }
    }
}

/**
 * Shared frosted glass colors for OutlinedTextField across all screens and dialogs.
 */
@Composable
fun glassTextFieldColors(accentColor: Color = BotanicalEmerald): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White.copy(alpha = 0.56f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.36f),
        disabledContainerColor = Color.White.copy(alpha = 0.20f),
        focusedBorderColor = accentColor.copy(alpha = 0.85f),
        unfocusedBorderColor = Color.White.copy(alpha = 0.82f),
        focusedLabelColor = accentColor,
        unfocusedLabelColor = MutedSlate,
        focusedTextColor = InkForest,
        unfocusedTextColor = InkForest,
        cursorColor = accentColor
    )
}

/**
 * Vibrant Blue Liquid Glassmorphism container specifically for the centerpiece timer card.
 */
@Composable
fun VibrantBlueLiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "blueLiquidPulse")
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blueShimmer"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = TimerRoyalBlue.copy(alpha = 0.45f),
                spotColor = TimerElectricCyan.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        TimerDeepCobalt,
                        TimerRoyalBlue,
                        Color(0xD40284C7),
                        TimerElectricCyan.copy(alpha = 0.82f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 900f)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(TimerGlowSky.copy(alpha = 0.42f), Color.Transparent),
                        center = Offset(size.width * (0.25f + 0.45f * shimmer), size.height * 0.20f),
                        radius = size.maxDimension * 0.58f
                    ),
                    radius = size.maxDimension * 0.58f,
                    center = Offset(size.width * (0.25f + 0.45f * shimmer), size.height * 0.20f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(TimerElectricCyan.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(size.width * (0.85f - 0.35f * shimmer), size.height * 0.85f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * (0.85f - 0.35f * shimmer), size.height * 0.85f)
                )
            }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.36f
                    )
                )
            }
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.82f),
                        TimerGlowSky.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.32f)
                    )
                ),
                shape = shape
            ),
        content = content
    )
}
