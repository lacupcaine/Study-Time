package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalStrings
import com.example.model.StudySessionDoc
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.AuroraSky
import com.example.ui.theme.BotanicalEmerald
import com.example.ui.theme.DeepForestGreen
import com.example.ui.theme.GoldenLeaf
import com.example.ui.theme.LiquidPurple
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TimerElectricCyan
import com.example.ui.theme.WarmAmberGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

private data class ForestTreePlacement(
    val session: StudySessionDoc,
    val worldX: Float, // normalized -1..1 on island
    val worldZ: Float, // normalized -1..1 on island
    val index: Int
)

private data class ProjectedTreeHit(
    val session: StudySessionDoc,
    val screenX: Float,
    val screenY: Float,
    val hitRadius: Float
)

/**
 * Interactive 3D isometric floating botanical forest diorama.
 * - Real 3D orbit rotation via horizontal drag
 * - Back-to-front depth sorting of terrain, stream, rocks, and every tree
 * - Staggered live growth animation from sprout -> sapling -> young -> mature -> golden tree
 * - Tap any tree to inspect its study session details inside a frosted glass overlay pill
 */
@Composable
fun Isometric3DForestScene(
    sessions: List<StudySessionDoc>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var orbitAngleDeg by remember { mutableFloatStateOf(32f) }
    var replayKey by remember { mutableIntStateOf(0) }
    var selectedSession by remember { mutableStateOf<StudySessionDoc?>(null) }

    // Master growth timeline (0f..1f) that animates every tree growing in staggered sequence
    val growthAnim = remember { Animatable(0f) }
    LaunchedEffect(replayKey, sessions.size) {
        growthAnim.snapTo(0.04f)
        growthAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2400, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "forest3DAmbient")
    val swayPhase by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway3D"
    )
    val waterPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waterShimmer"
    )
    val cloudDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloudDrift"
    )

    // Distribute trees harmoniously in organic concentric rings across the 3D island
    val placements = remember(sessions) {
        val capped = sessions.take(24)
        capped.mapIndexed { idx, session ->
            val goldenAngle = 2.3999632f // radians
            val r = if (capped.size == 1) 0f else (0.24f + 0.60f * kotlin.math.sqrt((idx + 0.4f) / capped.size))
            val theta = idx * goldenAngle + 0.55f
            ForestTreePlacement(
                session = session,
                worldX = (cos(theta) * r).coerceIn(-0.82f, 0.82f),
                worldZ = (sin(theta) * r).coerceIn(-0.82f, 0.82f),
                index = idx
            )
        }
    }

    // Latest projected hit targets for tap-to-inspect
    val hitTargets = remember { mutableListOf<ProjectedTreeHit>() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x88DFF5FF),
                        Color(0x66ECFDF5),
                        Color(0x55F6EFFF)
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.96f),
                        AuroraSky.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.55f)
                    )
                ),
                shape = RoundedCornerShape(30.dp)
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    orbitAngleDeg = (orbitAngleDeg + dragAmount * 0.35f) % 360f
                }
            }
            .pointerInput(placements) {
                detectTapGestures { tapOffset ->
                    val match = hitTargets
                        .reversed() // check foreground trees first
                        .firstOrNull { hit ->
                            hypot(tapOffset.x - hit.screenX, tapOffset.y - hit.screenY) <= hit.hitRadius
                        }
                    selectedSession = match?.session
                }
            }
            .testTag("forest_3d_scene")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.50f
            val islandCenterY = h * 0.59f
            val islandRadiusX = (w * 0.41f).coerceAtMost(260.dp.toPx())
            val islandDepth = (islandRadiusX * 0.30f).coerceAtLeast(32.dp.toPx())
            val isoYScale = 0.50f // crisp 2:1 isometric tilt
            val yawRad = orbitAngleDeg * (PI.toFloat() / 180f)
            val cosY = cos(yawRad)
            val sinY = sin(yawRad)

            fun project(wx: Float, wz: Float, wy: Float = 0f): Offset {
                val rx = wx * cosY - wz * sinY
                val rz = wx * sinY + wz * cosY
                return Offset(
                    x = cx + rx * islandRadiusX,
                    y = islandCenterY + rz * islandRadiusX * isoYScale - wy * islandRadiusX
                )
            }

            // 1. Soft sunlit sky glow & diagonal volumetric sunbeams
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66FFF7D6), Color(0x22FFFFFF), Color.Transparent),
                    center = Offset(w * 0.16f, h * 0.12f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.16f, h * 0.12f)
            )
            val beamPath = Path().apply {
                moveTo(w * 0.04f, 0f)
                lineTo(w * 0.32f, 0f)
                lineTo(w * 0.68f, h)
                lineTo(w * 0.28f, h)
                close()
            }
            drawPath(
                path = beamPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    start = Offset(w * 0.18f, 0f),
                    end = Offset(w * 0.52f, h * 0.90f)
                )
            )

            // 2. Drifting dreamy clouds behind the island
            drawSoftCloud(Offset(w * (0.12f + 0.18f * cloudDrift), h * 0.16f), 32.dp.toPx(), 0.72f)
            drawSoftCloud(Offset(w * (0.82f - 0.15f * cloudDrift), h * 0.12f), 26.dp.toPx(), 0.64f)

            // 3. Grounded floating shadow underneath the 3D island slab
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x38103C2D), Color(0x16103C2D), Color.Transparent),
                    center = Offset(cx, islandCenterY + islandDepth + 14.dp.toPx()),
                    radius = islandRadiusX * 0.96f
                ),
                topLeft = Offset(cx - islandRadiusX * 0.90f, islandCenterY + islandDepth - 4.dp.toPx()),
                size = Size(islandRadiusX * 1.80f, islandRadiusX * 0.44f)
            )

            // 4. 3D Isometric floating island base (soil/cliff + grass rim)
            val c0 = project(-1f, -1f)
            val c1 = project(1f, -1f)
            val c2 = project(1f, 1f)
            val c3 = project(-1f, 1f)
            val corners = listOf(c0, c1, c2, c3)

            // Draw the 4 vertical faces sorted back-to-front so only front-facing cliffs render cleanly
            data class CliffFace(val a: Offset, val b: Offset, val avgY: Float, val lightFactor: Float)
            val faces = listOf(
                CliffFace(c0, c1, (c0.y + c1.y) / 2f, 0.85f),
                CliffFace(c1, c2, (c1.y + c2.y) / 2f, 0.56f),
                CliffFace(c2, c3, (c2.y + c3.y) / 2f, 0.70f),
                CliffFace(c3, c0, (c3.y + c0.y) / 2f, 0.95f)
            ).sortedBy { it.avgY }

            faces.forEach { face ->
                val cliffPath = Path().apply {
                    moveTo(face.a.x, face.a.y)
                    lineTo(face.b.x, face.b.y)
                    lineTo(face.b.x, face.b.y + islandDepth)
                    lineTo(face.a.x, face.a.y + islandDepth)
                    close()
                }
                val soilTop = lerp(Color(0xFF5A3D28), Color(0xFFA0744D), face.lightFactor)
                val soilBottom = lerp(Color(0xFF332114), Color(0xFF6B4B32), face.lightFactor)
                drawPath(
                    path = cliffPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(soilTop, soilBottom),
                        startY = minOf(face.a.y, face.b.y),
                        endY = maxOf(face.a.y, face.b.y) + islandDepth
                    )
                )
                // Lush overhanging emerald turf rim
                val rimThickness = islandDepth * 0.24f
                val rimPath = Path().apply {
                    moveTo(face.a.x, face.a.y)
                    lineTo(face.b.x, face.b.y)
                    lineTo(face.b.x, face.b.y + rimThickness)
                    lineTo(face.a.x, face.a.y + rimThickness)
                    close()
                }
                val grassEdge = lerp(Color(0xFF146B48), Color(0xFF34C782), face.lightFactor)
                drawPath(path = rimPath, color = grassEdge)
            }

            // Top isometric grass surface
            val topPath = Path().apply {
                moveTo(corners[0].x, corners[0].y)
                lineTo(corners[1].x, corners[1].y)
                lineTo(corners[2].x, corners[2].y)
                lineTo(corners[3].x, corners[3].y)
                close()
            }
            drawPath(
                path = topPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFA3E8B5),
                        Color(0xFF5CD48C),
                        Color(0xFF2FA86B)
                    ),
                    start = Offset(cx - islandRadiusX * 0.6f, islandCenterY - islandRadiusX * 0.45f),
                    end = Offset(cx + islandRadiusX * 0.7f, islandCenterY + islandRadiusX * 0.45f)
                )
            )
            // Subtle crisp top meadow rim highlight
            drawPath(
                path = topPath,
                color = Color.White.copy(alpha = 0.55f),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // 5. Subtle isometric meadow grid lines for unmistakable 3D spatial depth
            for (g in -2..2) {
                val t = g * 0.36f
                val a = project(-0.92f, t)
                val b = project(0.92f, t)
                val c = project(t, -0.92f)
                val d = project(t, 0.92f)
                drawLine(Color.White.copy(alpha = 0.14f), a, b, strokeWidth = 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.14f), c, d, strokeWidth = 1.dp.toPx())
            }

            // 6. Sparkling curving stream pond across one corner of the meadow
            val pondCenter = project(-0.52f, 0.46f)
            drawOval(
                color = Color(0xFF178CB5).copy(alpha = 0.78f),
                topLeft = Offset(pondCenter.x - 28.dp.toPx(), pondCenter.y - 13.dp.toPx()),
                size = Size(56.dp.toPx(), 26.dp.toPx())
            )
            drawOval(
                brush = Brush.linearGradient(
                    listOf(TimerElectricCyan.copy(alpha = 0.85f), Color(0xFF7DD3FC).copy(alpha = 0.65f))
                ),
                topLeft = Offset(pondCenter.x - 24.dp.toPx(), pondCenter.y - 10.dp.toPx()),
                size = Size(48.dp.toPx(), 20.dp.toPx())
            )
            // Shimmering water ripple
            val rippleW = (14.dp.toPx() + 6.dp.toPx() * sin(waterPhase))
            drawOval(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(pondCenter.x - rippleW / 2f, pondCenter.y - 3.dp.toPx()),
                size = Size(rippleW, 6.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // 7. Tiny stepping stones & decorative meadow wildflowers
            listOf(
                project(0.55f, 0.58f) to Color(0xFFE2E8F0),
                project(-0.18f, 0.72f) to Color(0xFFCBD5E1),
                project(0.68f, -0.42f) to Color(0xFFFDF2F8)
            ).forEach { (pt, col) ->
                drawOval(
                    color = col.copy(alpha = 0.82f),
                    topLeft = Offset(pt.x - 5.dp.toPx(), pt.y - 2.8.dp.toPx()),
                    size = Size(10.dp.toPx(), 5.6.dp.toPx())
                )
            }

            // 8. Depth-sorted 3D growing trees (back-to-front!)
            hitTargets.clear()
            val growthGlobal = growthAnim.value

            if (placements.isEmpty()) {
                val p = project(0f, 0f)
                draw3DTree(
                    base = p,
                    tier = TreeGrowthTier.YOUNG_TREE,
                    accent = BotanicalEmerald,
                    growth = (growthGlobal * 1.15f).coerceIn(0.18f, 1f),
                    swayDeg = swayPhase * 2.5f,
                    scaleFactor = 1.15f,
                    isSelected = false,
                    sparklePhase = waterPhase
                )
            } else {
                val projected = placements.map { pl ->
                    val base = project(pl.worldX, pl.worldZ)
                    Triple(pl, base, base.y)
                }.sortedBy { it.third }

                val total = projected.size.coerceAtLeast(1)
                projected.forEach { (pl, base, _) ->
                    val startDelay = (pl.index.toFloat() / total) * 0.42f
                    val rawLocal = ((growthGlobal - startDelay) / 0.58f).coerceIn(0f, 1f)
                    // Organic springy overshoot as each tree pops up and grows tall
                    val localGrowth = easeOutBackClamped(rawLocal).coerceIn(0.08f, 1.08f)
                    val tier = pl.session.resolvedTreeTier()
                    val accent = Color(pl.session.subjectColorHex)
                    val isSelected = selectedSession?.id == pl.session.id
                    val sizeScale = when {
                        total <= 3 -> 1.12f
                        total <= 8 -> 0.96f
                        else -> 0.80f
                    }
                    val swayLocal = swayPhase * (1.8f + (pl.index % 3) * 0.7f)

                    draw3DTree(
                        base = base,
                        tier = tier,
                        accent = accent,
                        growth = localGrowth,
                        swayDeg = swayLocal,
                        scaleFactor = sizeScale,
                        isSelected = isSelected,
                        sparklePhase = waterPhase + pl.index * 0.9f
                    )

                    hitTargets.add(
                        ProjectedTreeHit(
                            session = pl.session,
                            screenX = base.x,
                            screenY = base.y - 24.dp.toPx() * sizeScale,
                            hitRadius = 28.dp.toPx() * sizeScale
                        )
                    )
                }
            }

            // 9. Floating golden fireflies / pollen sparkles around the forest canopy
            for (i in 0 until 7) {
                val angle = waterPhase * 0.65f + i * 1.1f
                val fx = cx + cos(angle) * islandRadiusX * (0.35f + (i % 3) * 0.22f)
                val fy = islandCenterY - 26.dp.toPx() - (i % 4) * 18.dp.toPx() + sin(angle * 1.8f) * 8.dp.toPx()
                val alpha = (0.35f + 0.55f * (0.5f + 0.5f * sin(waterPhase * 2f + i))).coerceIn(0.1f, 0.9f)
                drawCircle(
                    color = GoldenLeaf.copy(alpha = alpha),
                    radius = (2.2.dp.toPx() + (i % 2) * 1.dp.toPx()),
                    center = Offset(fx, fy)
                )
            }
        }

        // Top-end discreet Replay Growth frosted orb
        GlassIconButton(
            onClick = {
                selectedSession = null
                replayKey++
            },
            tint = Color.White.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .testTag("forest_replay_growth_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Replay,
                contentDescription = strings.replayGrowthLabel,
                tint = DeepForestGreen,
                modifier = Modifier.size(19.dp)
            )
        }

        // Subtle hint pill at bottom center
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.56f))
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = strings.dragToOrbitHint,
                style = MaterialTheme.typography.labelSmall,
                color = DeepForestGreen.copy(alpha = 0.82f),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Tap-to-inspect frosted glass tree popup
        AnimatedVisibility(
            visible = selectedSession != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            selectedSession?.let { session ->
                val accent = Color(session.subjectColorHex)
                GlassSubCard(
                    shape = RoundedCornerShape(20.dp),
                    tintColor = Color(0xD8FFFFFF),
                    borderColor = accent.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = session.subjectName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepForestGreen,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (session.quizPassed) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Verified",
                                        tint = WarmAmberGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = listOfNotNull(
                                    "${session.focusedMinutes}m · +${session.pointsEarned} pts",
                                    session.chapterTitle.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.close,
                            tint = MutedSlate,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .pointerInput(Unit) {
                                    detectTapGestures { selectedSession = null }
                                }
                        )
                    }
                }
            }
        }
    }
}

private fun easeOutBackClamped(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val x = t - 1f
    return 1f + c3 * x * x * x + c1 * x * x
}

private fun DrawScope.drawSoftCloud(center: Offset, size: Float, alpha: Float) {
    val color = Color.White.copy(alpha = alpha)
    drawCircle(color, radius = size * 0.48f, center = Offset(center.x - size * 0.42f, center.y))
    drawCircle(color, radius = size * 0.62f, center = Offset(center.x, center.y - size * 0.16f))
    drawCircle(color, radius = size * 0.42f, center = Offset(center.x + size * 0.46f, center.y + size * 0.04f))
}

private fun DrawScope.draw3DTree(
    base: Offset,
    tier: TreeGrowthTier,
    accent: Color,
    growth: Float,
    swayDeg: Float,
    scaleFactor: Float,
    isSelected: Boolean,
    sparklePhase: Float
) {
    val s = scaleFactor * density * growth
    val swayShift = (swayDeg * 0.65f) * s * 0.5f

    // Grounded elliptical 3D shadow angled right-downward
    drawOval(
        color = if (isSelected) LiquidPurple.copy(alpha = 0.34f) else Color(0x360E291F),
        topLeft = Offset(base.x - 10f * s, base.y - 4f * s),
        size = Size(26f * s, 9.5f * s)
    )
    if (isSelected) {
        drawOval(
            color = Color.White,
            topLeft = Offset(base.x - 17f * s, base.y - 8f * s),
            size = Size(34f * s, 14f * s),
            style = Stroke(width = 2.dp.toPx())
        )
    }

    val tierHeight = when (tier) {
        TreeGrowthTier.SAPLING -> 22f
        TreeGrowthTier.YOUNG_TREE -> 34f
        TreeGrowthTier.MATURE_TREE -> 46f
        TreeGrowthTier.GOLDEN_VERIFIED -> 52f
    } * s

    val trunkW = when (tier) {
        TreeGrowthTier.SAPLING -> 2.8f
        TreeGrowthTier.YOUNG_TREE -> 4.4f
        TreeGrowthTier.MATURE_TREE -> 6.0f
        TreeGrowthTier.GOLDEN_VERIFIED -> 6.6f
    } * s

    // Tapered shaded 3D trunk
    val trunkTopX = base.x + swayShift * 0.55f
    val trunkTopY = base.y - tierHeight * 0.56f
    val trunkPath = Path().apply {
        moveTo(base.x - trunkW * 0.62f, base.y)
        lineTo(trunkTopX - trunkW * 0.30f, trunkTopY)
        lineTo(trunkTopX + trunkW * 0.30f, trunkTopY)
        lineTo(base.x + trunkW * 0.62f, base.y)
        close()
    }
    val trunkLight = if (tier == TreeGrowthTier.GOLDEN_VERIFIED) Color(0xFFA06B38) else Color(0xFF8B5E3C)
    val trunkDark = Color(0xFF472C1A)
    drawPath(
        path = trunkPath,
        brush = Brush.horizontalGradient(
            colors = listOf(trunkLight, trunkDark),
            startX = base.x - trunkW,
            endX = base.x + trunkW
        )
    )

    // Volumetric 3D canopy color blending subject hue with botanical richness
    val crownBase = when (tier) {
        TreeGrowthTier.GOLDEN_VERIFIED -> lerp(GoldenLeaf, WarmAmberGold, 0.25f)
        TreeGrowthTier.MATURE_TREE -> lerp(BotanicalEmerald, accent, 0.42f)
        TreeGrowthTier.YOUNG_TREE -> lerp(Color(0xFF34D399), accent, 0.32f)
        TreeGrowthTier.SAPLING -> Color(0xFF4ADE80)
    }
    val crownHighlight = lerp(crownBase, Color.White, 0.46f)
    val crownShadow = lerp(crownBase, Color(0xFF0B3224), 0.45f)

    fun draw3DFoliageOrb(center: Offset, radius: Float) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(crownHighlight, crownBase, crownShadow),
                center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
                radius = radius * 1.45f
            ),
            radius = radius,
            center = center
        )
    }

    val canopyCenter = Offset(base.x + swayShift, base.y - tierHeight * 0.72f)

    when (tier) {
        TreeGrowthTier.SAPLING -> {
            // Small blooming flower on the 3D meadow
            val stemTop = Offset(base.x + swayShift * 0.7f, base.y - tierHeight * 0.88f)
            drawLine(
                color = Color(0xFF15803D),
                start = base,
                end = stemTop,
                strokeWidth = (2.2f * s).coerceAtLeast(2f),
                cap = StrokeCap.Round
            )
            // Tiny twin leaves
            drawOval(
                color = Color(0xFF34D399),
                topLeft = Offset(base.x - 6.5f * s, base.y - tierHeight * 0.45f),
                size = Size(6.5f * s, 3.6f * s)
            )
            drawOval(
                color = Color(0xFF4ADE80),
                topLeft = Offset(base.x + 0.5f * s, base.y - tierHeight * 0.52f),
                size = Size(6.2f * s, 3.4f * s)
            )
            // 6 radial petals + sunlit golden center
            val petalColor = if (accent == BotanicalEmerald) Color(0xFFF472B6) else lerp(accent, Color(0xFFF9A8D4), 0.55f)
            val pDist = 4.6f * s
            val pRadius = 3.6f * s
            for (i in 0 until 6) {
                val a = (i * 60.0) * (PI / 180.0)
                val pc = Offset(stemTop.x + (cos(a) * pDist).toFloat(), stemTop.y + (sin(a) * pDist).toFloat())
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, petalColor)),
                    radius = pRadius,
                    center = pc
                )
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFFF8C5), GoldenLeaf, WarmAmberGold)),
                radius = 3.1f * s,
                center = stemTop
            )
        }

        TreeGrowthTier.YOUNG_TREE -> {
            draw3DFoliageOrb(Offset(canopyCenter.x + 6f * s, canopyCenter.y + 4f * s), 10.5f * s)
            draw3DFoliageOrb(Offset(canopyCenter.x - 6f * s, canopyCenter.y + 2f * s), 11.5f * s)
            draw3DFoliageOrb(Offset(canopyCenter.x, canopyCenter.y - 8f * s), 12f * s)
        }

        TreeGrowthTier.MATURE_TREE, TreeGrowthTier.GOLDEN_VERIFIED -> {
            if (tier == TreeGrowthTier.GOLDEN_VERIFIED) {
                // Radiant golden aura behind verified trees
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GoldenLeaf.copy(alpha = 0.48f), Color.Transparent),
                        center = canopyCenter,
                        radius = 30f * s
                    ),
                    radius = 30f * s,
                    center = canopyCenter
                )
            }
            // Layered 3D volumetric cluster (shadowed underside -> sides -> sunlit crown)
            draw3DFoliageOrb(Offset(canopyCenter.x + 11f * s, canopyCenter.y + 6f * s), 12.5f * s)
            draw3DFoliageOrb(Offset(canopyCenter.x - 11f * s, canopyCenter.y + 5f * s), 13.5f * s)
            draw3DFoliageOrb(Offset(canopyCenter.x + 4f * s, canopyCenter.y - 5f * s), 14f * s)
            draw3DFoliageOrb(Offset(canopyCenter.x - 5f * s, canopyCenter.y - 6f * s), 14.5f * s)
            draw3DFoliageOrb(Offset(canopyCenter.x, canopyCenter.y - 14f * s), 12f * s)

            // Blossom / golden fruit sparkles
            val dotColor = if (tier == TreeGrowthTier.GOLDEN_VERIFIED) Color.White else GoldenLeaf
            val pulseAlpha = 0.65f + 0.35f * sin(sparklePhase * 2f)
            listOf(
                Offset(-6f, -8f),
                Offset(7f, -3f),
                Offset(1f, -16f)
            ).forEach { delta ->
                drawCircle(
                    color = dotColor.copy(alpha = pulseAlpha),
                    radius = (if (tier == TreeGrowthTier.GOLDEN_VERIFIED) 2.5f else 1.8f) * max(s, 0.8f),
                    center = Offset(canopyCenter.x + delta.x * s, canopyCenter.y + delta.y * s)
                )
            }
        }
    }
}
