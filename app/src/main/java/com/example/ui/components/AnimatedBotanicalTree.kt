package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.GoldenLeaf
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.WarmAmberGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class TreeGrowthTier {
    SAPLING,
    YOUNG_TREE,
    MATURE_TREE,
    GOLDEN_VERIFIED
}

/**
 * Multi-stage animated botanical tree that grows smoothly with session progress
 * (seed -> sprout -> sapling -> healthy canopy -> blooming/golden tree with wind sway & fireflies).
 */
@Composable
fun AnimatedBotanicalTree(
    progress: Float,
    accentColor: Color = BotanicalEmerald,
    tier: TreeGrowthTier? = null,
    isPaused: Boolean = false,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progress.coerceIn(0.05f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "treeGrowth"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "treeSway")
    val swayPhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPaused) 6500 else 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800),
            repeatMode = RepeatMode.Restart
        ),
        label = "particles"
    )

    val effectiveTier = tier ?: when {
        animatedProgress >= 0.98f -> TreeGrowthTier.MATURE_TREE
        animatedProgress >= 0.60f -> TreeGrowthTier.YOUNG_TREE
        else -> TreeGrowthTier.SAPLING
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.86f
        val centerX = w * 0.5f

        // Soft botanical ground glow
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(centerX, groundY),
                radius = w * 0.36f
            ),
            topLeft = Offset(centerX - w * 0.34f, groundY - h * 0.07f),
            size = Size(w * 0.68f, h * 0.14f)
        )

        // Rich soil mound
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF6D4C41), Color(0xFF4E342E))
            ),
            topLeft = Offset(centerX - w * 0.22f, groundY - h * 0.03f),
            size = Size(w * 0.44f, h * 0.075f)
        )

        val swayDegrees = swayPhase * (if (isPaused) 1.2f else 3.4f)
        val trunkHeight = h * (0.18f + 0.36f * animatedProgress)
        val trunkWidth = (w * (0.022f + 0.032f * animatedProgress)).coerceAtLeast(6f)
        val topY = groundY - trunkHeight

        rotate(degrees = swayDegrees, pivot = Offset(centerX, groundY)) {
            // Trunk with organic taper
            val trunkPath = Path().apply {
                moveTo(centerX - trunkWidth * 0.7f, groundY)
                quadraticTo(
                    centerX - trunkWidth * 0.3f,
                    groundY - trunkHeight * 0.5f,
                    centerX - trunkWidth * 0.24f,
                    topY
                )
                lineTo(centerX + trunkWidth * 0.24f, topY)
                quadraticTo(
                    centerX + trunkWidth * 0.3f,
                    groundY - trunkHeight * 0.5f,
                    centerX + trunkWidth * 0.7f,
                    groundY
                )
                close()
            }
            val trunkColor = if (effectiveTier == TreeGrowthTier.GOLDEN_VERIFIED) {
                Color(0xFF8D5B2D)
            } else {
                Color(0xFF6B472E)
            }
            drawPath(
                path = trunkPath,
                brush = Brush.verticalGradient(listOf(trunkColor.copy(alpha = 0.9f), Color(0xFF4A2F1D)))
            )

            // Branches once beyond sprout
            if (animatedProgress > 0.25f) {
                val branchSpread = w * 0.14f * animatedProgress
                val branchStartY = groundY - trunkHeight * 0.58f
                drawLine(
                    color = trunkColor,
                    start = Offset(centerX, branchStartY),
                    end = Offset(centerX - branchSpread, branchStartY - trunkHeight * 0.22f),
                    strokeWidth = trunkWidth * 0.38f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = trunkColor,
                    start = Offset(centerX, branchStartY - trunkHeight * 0.08f),
                    end = Offset(centerX + branchSpread * 0.95f, branchStartY - trunkHeight * 0.26f),
                    strokeWidth = trunkWidth * 0.34f,
                    cap = StrokeCap.Round
                )
            }

            // Canopy colors
            val primaryLeaf = if (effectiveTier == TreeGrowthTier.GOLDEN_VERIFIED) {
                WarmAmberGold
            } else {
                accentColor
            }
            val highlightLeaf = if (effectiveTier == TreeGrowthTier.GOLDEN_VERIFIED) {
                GoldenLeaf
            } else {
                Color(
                    red = (accentColor.red + 0.22f).coerceAtMost(1f),
                    green = (accentColor.green + 0.22f).coerceAtMost(1f),
                    blue = (accentColor.blue + 0.14f).coerceAtMost(1f)
                )
            }
            val deepLeaf = Color(
                red = (primaryLeaf.red * 0.72f),
                green = (primaryLeaf.green * 0.76f),
                blue = (primaryLeaf.blue * 0.78f)
            )

            if (effectiveTier == TreeGrowthTier.SAPLING) {
                // Delicate blooming small flower for short / 15-min focus sessions
                val stemColor = Color(0xFF1E8E5A)
                val leafLight = Color(0xFF6EE7B7)
                val flowerHeight = h * (0.28f + 0.16f * animatedProgress)
                val flowerTopY = groundY - flowerHeight

                // Slender curved stem
                val stemPath = Path().apply {
                    moveTo(centerX, groundY)
                    quadraticTo(
                        centerX - w * 0.04f,
                        groundY - flowerHeight * 0.5f,
                        centerX,
                        flowerTopY
                    )
                }
                drawPath(
                    path = stemPath,
                    color = stemColor,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = (w * 0.026f).coerceAtLeast(5f),
                        cap = StrokeCap.Round
                    )
                )

                // Twin curved leaves along the stem
                val leafW = w * 0.14f
                val leafH = w * 0.075f
                val leafY = groundY - flowerHeight * 0.44f
                rotate(degrees = -28f, pivot = Offset(centerX, leafY)) {
                    drawOval(
                        brush = Brush.linearGradient(listOf(leafLight, stemColor)),
                        topLeft = Offset(centerX - leafW, leafY - leafH * 0.5f),
                        size = Size(leafW, leafH)
                    )
                }
                rotate(degrees = 26f, pivot = Offset(centerX, leafY - h * 0.04f)) {
                    drawOval(
                        brush = Brush.linearGradient(listOf(leafLight, stemColor)),
                        topLeft = Offset(centerX, leafY - h * 0.04f - leafH * 0.5f),
                        size = Size(leafW * 0.92f, leafH * 0.92f)
                    )
                }

                // Soft glowing aura behind the petals
                val petalDist = w * (0.088f + 0.028f * animatedProgress)
                val petalRadius = w * (0.068f + 0.018f * animatedProgress)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LiquidRose.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(centerX, flowerTopY),
                        radius = petalDist * 2.4f
                    ),
                    radius = petalDist * 2.4f,
                    center = Offset(centerX, flowerTopY)
                )

                // 6 rounded overlapping blossom petals
                val petalOuter = if (accentColor == BotanicalEmerald) LiquidRose else Color(
                    red = ((accentColor.red + 0.96f) / 2f).coerceAtMost(1f),
                    green = ((accentColor.green + 0.60f) / 2f).coerceAtMost(1f),
                    blue = ((accentColor.blue + 0.82f) / 2f).coerceAtMost(1f)
                )
                val petalInner = Color.White
                for (i in 0 until 6) {
                    val angle = (i * 60.0) * (PI / 180.0)
                    val px = centerX + (cos(angle) * petalDist).toFloat()
                    val py = flowerTopY + (sin(angle) * petalDist).toFloat()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(petalInner, petalOuter),
                            center = Offset(px - petalRadius * 0.25f, py - petalRadius * 0.25f),
                            radius = petalRadius * 1.45f
                        ),
                        radius = petalRadius,
                        center = Offset(px, py)
                    )
                }

                // Warm sunlit golden flower center
                val centerR = w * 0.056f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF8C5), GoldenLeaf, WarmAmberGold),
                        center = Offset(centerX - centerR * 0.25f, flowerTopY - centerR * 0.25f),
                        radius = centerR * 1.4f
                    ),
                    radius = centerR,
                    center = Offset(centerX, flowerTopY)
                )
            } else if (animatedProgress < 0.30f) {
                // Sprout twin leaves
                val leafRadius = w * (0.065f + 0.05f * animatedProgress)
                drawOval(
                    brush = Brush.linearGradient(listOf(highlightLeaf, primaryLeaf)),
                    topLeft = Offset(centerX - leafRadius * 1.4f, topY - leafRadius * 0.6f),
                    size = Size(leafRadius * 1.35f, leafRadius * 0.8f)
                )
                drawOval(
                    brush = Brush.linearGradient(listOf(highlightLeaf, primaryLeaf)),
                    topLeft = Offset(centerX + leafRadius * 0.05f, topY - leafRadius * 0.7f),
                    size = Size(leafRadius * 1.35f, leafRadius * 0.8f)
                )
            } else {
                // Lush layered botanical canopy
                val canopyScale = (0.48f + 0.52f * animatedProgress)
                val mainR = w * 0.18f * canopyScale
                val sideR = w * 0.135f * canopyScale

                // Back foliage
                drawCircle(
                    color = deepLeaf,
                    radius = sideR * 1.05f,
                    center = Offset(centerX - mainR * 0.85f, topY + mainR * 0.22f)
                )
                drawCircle(
                    color = deepLeaf,
                    radius = sideR * 1.02f,
                    center = Offset(centerX + mainR * 0.85f, topY + mainR * 0.18f)
                )
                // Main upper foliage
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(highlightLeaf, primaryLeaf),
                        center = Offset(centerX - mainR * 0.25f, topY - mainR * 0.35f),
                        radius = mainR * 1.4f
                    ),
                    radius = mainR,
                    center = Offset(centerX, topY - mainR * 0.12f)
                )
                // Secondary front puffs
                drawCircle(
                    brush = Brush.radialGradient(listOf(highlightLeaf, primaryLeaf)),
                    radius = sideR * 0.92f,
                    center = Offset(centerX - mainR * 0.72f, topY + mainR * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(highlightLeaf, primaryLeaf)),
                    radius = sideR * 0.9f,
                    center = Offset(centerX + mainR * 0.72f, topY + mainR * 0.05f)
                )

                // Blossoms or golden fruits for Mature & Golden Verified tiers
                if (effectiveTier == TreeGrowthTier.MATURE_TREE || effectiveTier == TreeGrowthTier.GOLDEN_VERIFIED) {
                    val blossomColor = if (effectiveTier == TreeGrowthTier.GOLDEN_VERIFIED) Color.White else LiquidRose
                    val blossoms = listOf(
                        Offset(centerX - mainR * 0.55f, topY - mainR * 0.25f),
                        Offset(centerX + mainR * 0.45f, topY - mainR * 0.35f),
                        Offset(centerX + mainR * 0.75f, topY + mainR * 0.10f),
                        Offset(centerX - mainR * 0.15f, topY + mainR * 0.28f),
                        Offset(centerX - mainR * 0.82f, topY + mainR * 0.16f)
                    )
                    blossoms.forEachIndexed { idx, pos ->
                        val pulse = 1f + 0.15f * sin(particlePhase + idx)
                        drawCircle(
                            color = blossomColor.copy(alpha = 0.92f),
                            radius = (w * 0.018f) * pulse,
                            center = pos
                        )
                        drawCircle(
                            color = GoldenLeaf,
                            radius = (w * 0.008f),
                            center = pos
                        )
                    }
                }
            }
        }

        // Floating luminous firefly / pollen particles around tree
        if (animatedProgress > 0.35f) {
            val particleCount = if (effectiveTier == TreeGrowthTier.GOLDEN_VERIFIED) 8 else 5
            for (i in 0 until particleCount) {
                val angle = particlePhase + i * (2f * PI.toFloat() / particleCount)
                val orbitX = centerX + cos(angle) * (w * 0.26f)
                val orbitY = (topY + h * 0.04f) + sin(angle * 1.4f) * (h * 0.11f)
                val glowColor = if (effectiveTier == TreeGrowthTier.GOLDEN_VERIFIED) GoldenLeaf else Color.White
                drawCircle(
                    color = glowColor.copy(alpha = 0.65f),
                    radius = 3.5f + 1.5f * sin(particlePhase + i),
                    center = Offset(orbitX, orbitY)
                )
            }
        }
    }
}
