package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AnimalSpecies
import com.example.data.CropType
import com.example.data.FarmGood
import com.example.ui.theme.AnimalCombRed
import com.example.ui.theme.AnimalFeatherCream
import com.example.ui.theme.AnimalHoneyAmber
import com.example.ui.theme.AnimalMilkCream
import com.example.ui.theme.AnimalPigRosy
import com.example.ui.theme.AnimalPigSnout
import com.example.ui.theme.AnimalSpotCharcoal
import com.example.ui.theme.AnimalTruffleBrown
import com.example.ui.theme.CropBerryRuby
import com.example.ui.theme.CropCarrotOrange
import com.example.ui.theme.CropCornYellow
import com.example.ui.theme.CropPumpkinOrange
import com.example.ui.theme.CropSproutGreen
import com.example.ui.theme.CropStemGreen
import com.example.ui.theme.CropSunflowerCenter
import com.example.ui.theme.CropSunflowerPetal
import com.example.ui.theme.CropWheatGold
import com.example.ui.theme.CropWheatShade
import com.example.ui.theme.LocalFarmColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CropArtCanvas(
    crop: CropType,
    progress: Float,
    watered: Boolean,
    isReady: Boolean,
    modifier: Modifier = Modifier
) {
    val farmColors = LocalFarmColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "crop_sway")
    val sway by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val soilColor = if (watered) farmColors.soilWet else farmColors.soilDry

        // Furrowed soil bed base
        drawRoundRect(
            color = soilColor,
            topLeft = Offset(w * 0.06f, h * 0.56f),
            size = Size(w * 0.88f, h * 0.36f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        // Subtle soil ridge lines
        for (i in 0..2) {
            val y = h * (0.66f + i * 0.09f)
            drawLine(
                color = farmColors.soilRim.copy(alpha = 0.35f),
                start = Offset(w * 0.16f, y),
                end = Offset(w * 0.84f, y),
                strokeWidth = w * 0.025f,
                cap = StrokeCap.Round
            )
        }

        if (crop == CropType.NONE) {
            // Subtle tilled diamond marks
            drawCircle(
                color = farmColors.soilRim.copy(alpha = 0.45f),
                radius = w * 0.035f,
                center = Offset(w * 0.38f, h * 0.72f)
            )
            drawCircle(
                color = farmColors.soilRim.copy(alpha = 0.45f),
                radius = w * 0.035f,
                center = Offset(w * 0.62f, h * 0.72f)
            )
            return@Canvas
        }

        val swayOffset = sway * w * 0.025f * progress.coerceAtLeast(0.2f)

        when {
            progress < 0.35f -> drawSprout(w, h, swayOffset)
            progress < 0.98f -> drawMidGrowth(crop, w, h, swayOffset)
            else -> drawRipeCrop(crop, w, h, swayOffset)
        }

        // Sparkling dew droplets if watered
        if (watered && !isReady) {
            drawCircle(
                color = farmColors.dewBlue,
                radius = w * 0.055f,
                center = Offset(w * 0.82f, h * 0.22f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.75f),
                radius = w * 0.02f,
                center = Offset(w * 0.80f, h * 0.20f)
            )
        }

        // Golden harvest sparkles when ready
        if (isReady) {
            drawSparkle(Offset(w * 0.2f, h * 0.22f), w * 0.08f, farmColors.ripeShimmer.copy(alpha = shimmerAlpha))
            drawSparkle(Offset(w * 0.82f, h * 0.28f), w * 0.065f, farmColors.ripeShimmer.copy(alpha = 1.2f - shimmerAlpha))
        }
    }
}

private fun DrawScope.drawSprout(w: Float, h: Float, sway: Float) {
    val base = Offset(w * 0.5f, h * 0.66f)
    val tip = Offset(w * 0.5f + sway, h * 0.46f)
    drawLine(
        color = CropStemGreen,
        start = base,
        end = tip,
        strokeWidth = w * 0.055f,
        cap = StrokeCap.Round
    )
    drawOval(
        color = CropSproutGreen,
        topLeft = Offset(tip.x - w * 0.16f, tip.y - h * 0.08f),
        size = Size(w * 0.16f, h * 0.1f)
    )
    drawOval(
        color = CropSproutGreen,
        topLeft = Offset(tip.x, tip.y - h * 0.1f),
        size = Size(w * 0.16f, h * 0.1f)
    )
}

private fun DrawScope.drawMidGrowth(crop: CropType, w: Float, h: Float, sway: Float) {
    val stems = listOf(0.36f, 0.5f, 0.64f)
    stems.forEach { rx ->
        drawLine(
            color = CropStemGreen,
            start = Offset(w * rx, h * 0.68f),
            end = Offset(w * rx + sway, h * 0.34f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = CropSproutGreen,
            radius = w * 0.09f,
            center = Offset(w * rx + sway, h * 0.34f)
        )
    }
    if (crop == CropType.SUNFLOWER || crop == CropType.STRAWBERRY) {
        drawCircle(
            color = if (crop == CropType.SUNFLOWER) CropSunflowerPetal else CropBerryRuby,
            radius = w * 0.06f,
            center = Offset(w * 0.5f + sway, h * 0.3f)
        )
    }
}

private fun DrawScope.drawRipeCrop(crop: CropType, w: Float, h: Float, sway: Float) {
    when (crop) {
        CropType.WHEAT -> {
            val xs = listOf(0.32f, 0.5f, 0.68f)
            xs.forEach { rx ->
                drawLine(
                    color = CropWheatShade,
                    start = Offset(w * rx, h * 0.68f),
                    end = Offset(w * rx + sway, h * 0.22f),
                    strokeWidth = w * 0.05f,
                    cap = StrokeCap.Round
                )
                for (k in 0..3) {
                    val py = h * (0.24f + k * 0.085f)
                    drawOval(
                        color = CropWheatGold,
                        topLeft = Offset(w * rx + sway - w * 0.075f, py),
                        size = Size(w * 0.15f, h * 0.085f)
                    )
                }
            }
        }
        CropType.CARROT -> {
            val xs = listOf(0.35f, 0.62f)
            xs.forEach { rx ->
                // Leafy green plume
                drawLine(CropStemGreen, Offset(w * rx, h * 0.50f), Offset(w * rx - w * 0.08f + sway, h * 0.24f), w * 0.045f, StrokeCap.Round)
                drawLine(CropSproutGreen, Offset(w * rx, h * 0.50f), Offset(w * rx + sway, h * 0.20f), w * 0.05f, StrokeCap.Round)
                drawLine(CropStemGreen, Offset(w * rx, h * 0.50f), Offset(w * rx + w * 0.08f + sway, h * 0.25f), w * 0.045f, StrokeCap.Round)
                // Orange carrot shoulders peeking out of soil
                val path = Path().apply {
                    moveTo(w * rx - w * 0.11f, h * 0.48f)
                    lineTo(w * rx + w * 0.11f, h * 0.48f)
                    lineTo(w * rx, h * 0.78f)
                    close()
                }
                drawPath(path, CropCarrotOrange)
            }
        }
        CropType.STRAWBERRY -> {
            // Bushy leaves
            drawCircle(CropStemGreen, w * 0.22f, Offset(w * 0.5f + sway * 0.5f, h * 0.46f))
            drawCircle(CropSproutGreen, w * 0.16f, Offset(w * 0.34f + sway * 0.5f, h * 0.52f))
            drawCircle(CropSproutGreen, w * 0.16f, Offset(w * 0.66f + sway * 0.5f, h * 0.52f))
            // Ruby berries
            val berries = listOf(
                Offset(w * 0.38f + sway * 0.6f, h * 0.52f),
                Offset(w * 0.61f + sway * 0.6f, h * 0.50f),
                Offset(w * 0.50f + sway * 0.6f, h * 0.36f)
            )
            berries.forEach { pos ->
                drawCircle(CropBerryRuby, w * 0.095f, pos)
                drawCircle(CropWheatGold, w * 0.018f, pos + Offset(-w * 0.025f, -w * 0.01f))
                drawCircle(CropWheatGold, w * 0.018f, pos + Offset(w * 0.025f, w * 0.02f))
            }
        }
        CropType.CORN -> {
            val xs = listOf(0.36f, 0.64f)
            xs.forEach { rx ->
                drawLine(CropStemGreen, Offset(w * rx, h * 0.68f), Offset(w * rx + sway, h * 0.22f), w * 0.07f, StrokeCap.Round)
                drawRoundRect(
                    color = CropCornYellow,
                    topLeft = Offset(w * rx + sway - w * 0.09f, h * 0.26f),
                    size = Size(w * 0.18f, h * 0.30f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                )
                // Husks
                drawLine(CropSproutGreen, Offset(w * rx - w * 0.09f, h * 0.56f), Offset(w * rx - w * 0.14f + sway, h * 0.36f), w * 0.045f, StrokeCap.Round)
                drawLine(CropSproutGreen, Offset(w * rx + w * 0.09f, h * 0.56f), Offset(w * rx + w * 0.14f + sway, h * 0.36f), w * 0.045f, StrokeCap.Round)
            }
        }
        CropType.SUNFLOWER -> {
            val center = Offset(w * 0.5f + sway, h * 0.32f)
            drawLine(CropStemGreen, Offset(w * 0.5f, h * 0.68f), center, w * 0.065f, StrokeCap.Round)
            drawOval(CropSproutGreen, Offset(w * 0.30f, h * 0.48f), Size(w * 0.2f, h * 0.1f))
            drawOval(CropSproutGreen, Offset(w * 0.50f, h * 0.50f), Size(w * 0.2f, h * 0.1f))
            val petalCount = 10
            for (i in 0 until petalCount) {
                val angle = (2.0 * PI * i / petalCount).toFloat()
                val px = center.x + cos(angle) * w * 0.16f
                val py = center.y + sin(angle) * w * 0.16f
                drawCircle(CropSunflowerPetal, w * 0.075f, Offset(px, py))
            }
            drawCircle(CropSunflowerCenter, w * 0.12f, center)
        }
        CropType.PUMPKIN -> {
            // Curly green vine & stem
            drawLine(CropStemGreen, Offset(w * 0.5f, h * 0.34f), Offset(w * 0.54f + sway, h * 0.22f), w * 0.065f, StrokeCap.Round)
            drawCircle(CropSproutGreen, w * 0.09f, Offset(w * 0.36f, h * 0.36f))
            // Plump ribbed pumpkin
            drawOval(CropPumpkinOrange, Offset(w * 0.18f, h * 0.34f), Size(w * 0.34f, h * 0.36f))
            drawOval(CropPumpkinOrange, Offset(w * 0.48f, h * 0.34f), Size(w * 0.34f, h * 0.36f))
            drawOval(CropCarrotOrange, Offset(w * 0.30f, h * 0.32f), Size(w * 0.40f, h * 0.40f))
        }
        CropType.NONE -> Unit
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    drawLine(color, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), radius * 0.38f, StrokeCap.Round)
    drawLine(color, Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), radius * 0.38f, StrokeCap.Round)
}

@Composable
fun AnimalArtCanvas(
    species: AnimalSpecies,
    isReady: Boolean,
    modifier: Modifier = Modifier
) {
    val farmColors = LocalFarmColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "animal_breathe")
    val bob by infiniteTransition.animateFloat(
        initialValue = -0.8f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val dy = bob * (h * 0.01f)

        // Directional golden-hour ground shadow cast toward lower-right
        drawOval(
            color = com.example.ui.theme.WorldShadowOlive.copy(alpha = 0.30f),
            topLeft = Offset(w * 0.16f, h * 0.72f),
            size = Size(w * 0.72f, h * 0.18f)
        )

        when (species) {
            AnimalSpecies.HEN -> {
                // Feet & legs
                drawLine(CropWheatShade, Offset(w * 0.43f, h * 0.68f), Offset(w * 0.42f, h * 0.82f), w * 0.036f, StrokeCap.Round)
                drawLine(CropWheatShade, Offset(w * 0.56f, h * 0.68f), Offset(w * 0.57f, h * 0.82f), w * 0.036f, StrokeCap.Round)
                // Tail feathers (russet & deep shade)
                val tail = Path().apply {
                    moveTo(w * 0.28f, h * 0.50f + dy)
                    lineTo(w * 0.12f, h * 0.34f + dy)
                    lineTo(w * 0.24f, h * 0.40f + dy)
                    lineTo(w * 0.16f, h * 0.28f + dy)
                    lineTo(w * 0.34f, h * 0.42f + dy)
                    close()
                }
                drawPath(tail, com.example.ui.theme.AnimalFeatherRusset)
                // Shaded body (Heritage Rhode Island / speckled russet-cream plumage)
                drawOval(
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(com.example.ui.theme.AnimalFeatherRusset, AnimalTruffleBrown),
                        start = Offset(w * 0.25f, h * 0.36f),
                        end = Offset(w * 0.72f, h * 0.76f)
                    ),
                    topLeft = Offset(w * 0.22f, h * 0.40f + dy),
                    size = Size(w * 0.50f, h * 0.34f)
                )
                // Layered wing feathers
                drawOval(
                    color = AnimalFeatherCream.copy(alpha = 0.55f),
                    topLeft = Offset(w * 0.30f, h * 0.47f + dy),
                    size = Size(w * 0.28f, h * 0.16f)
                )
                // Neck & head
                drawOval(
                    color = com.example.ui.theme.AnimalFeatherRusset,
                    topLeft = Offset(w * 0.54f, h * 0.28f + dy),
                    size = Size(w * 0.20f, h * 0.26f)
                )
                // Natural comb & wattle
                drawOval(AnimalCombRed, Offset(w * 0.58f, h * 0.22f + dy), Size(w * 0.12f, h * 0.08f))
                drawCircle(AnimalCombRed, w * 0.035f, Offset(w * 0.72f, h * 0.42f + dy))
                // Beak & dark eye
                val beak = Path().apply {
                    moveTo(w * 0.72f, h * 0.35f + dy)
                    lineTo(w * 0.84f, h * 0.38f + dy)
                    lineTo(w * 0.72f, h * 0.41f + dy)
                    close()
                }
                drawPath(beak, CropWheatGold)
                drawCircle(AnimalSpotCharcoal, w * 0.025f, Offset(w * 0.67f, h * 0.34f + dy))
            }
            AnimalSpecies.COW -> {
                // Back legs
                drawLine(AnimalSpotCharcoal.copy(alpha = 0.8f), Offset(w * 0.32f, h * 0.66f), Offset(w * 0.32f, h * 0.82f), w * 0.048f, StrokeCap.Round)
                drawLine(AnimalSpotCharcoal.copy(alpha = 0.8f), Offset(w * 0.58f, h * 0.66f), Offset(w * 0.58f, h * 0.82f), w * 0.048f, StrokeCap.Round)
                // Front legs
                drawLine(AnimalFeatherCream, Offset(w * 0.25f, h * 0.65f), Offset(w * 0.25f, h * 0.83f), w * 0.052f, StrokeCap.Round)
                drawLine(AnimalFeatherCream, Offset(w * 0.63f, h * 0.65f), Offset(w * 0.63f, h * 0.83f), w * 0.052f, StrokeCap.Round)
                // Shaded torso
                drawRoundRect(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(AnimalMilkCream, AnimalFeatherCream, com.example.ui.theme.WorldHudMuted),
                        startY = h * 0.36f,
                        endY = h * 0.72f
                    ),
                    topLeft = Offset(w * 0.16f, h * 0.38f + dy),
                    size = Size(w * 0.56f, h * 0.33f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                )
                // Natural Holstein patches
                drawOval(AnimalSpotCharcoal, Offset(w * 0.26f, h * 0.41f + dy), Size(w * 0.18f, h * 0.16f))
                drawOval(AnimalSpotCharcoal, Offset(w * 0.48f, h * 0.50f + dy), Size(w * 0.15f, h * 0.14f))
                // Neck & head
                drawRoundRect(
                    color = AnimalFeatherCream,
                    topLeft = Offset(w * 0.62f, h * 0.28f + dy),
                    size = Size(w * 0.24f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                // Soft muzzle
                drawRoundRect(
                    color = AnimalPigRosy,
                    topLeft = Offset(w * 0.68f, h * 0.42f + dy),
                    size = Size(w * 0.19f, h * 0.11f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                // Short horns & ears
                drawLine(CropWheatShade, Offset(w * 0.66f, h * 0.29f + dy), Offset(w * 0.63f, h * 0.21f + dy), w * 0.032f, StrokeCap.Round)
                drawLine(CropWheatShade, Offset(w * 0.79f, h * 0.29f + dy), Offset(w * 0.82f, h * 0.21f + dy), w * 0.032f, StrokeCap.Round)
                drawCircle(AnimalSpotCharcoal, w * 0.024f, Offset(w * 0.71f, h * 0.36f + dy))
                drawCircle(AnimalSpotCharcoal, w * 0.024f, Offset(w * 0.79f, h * 0.36f + dy))
            }
            AnimalSpecies.SHEEP -> {
                // Slender dark legs
                drawLine(AnimalSpotCharcoal, Offset(w * 0.30f, h * 0.66f), Offset(w * 0.30f, h * 0.82f), w * 0.044f, StrokeCap.Round)
                drawLine(AnimalSpotCharcoal, Offset(w * 0.40f, h * 0.66f), Offset(w * 0.40f, h * 0.80f), w * 0.04f, StrokeCap.Round)
                drawLine(AnimalSpotCharcoal, Offset(w * 0.56f, h * 0.66f), Offset(w * 0.56f, h * 0.82f), w * 0.044f, StrokeCap.Round)
                // Shaded fleece coat (base shadow + sunlit top fleece)
                drawOval(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(AnimalMilkCream, AnimalFeatherCream, com.example.ui.theme.WorldHudMuted),
                        startY = h * 0.34f,
                        endY = h * 0.72f
                    ),
                    topLeft = Offset(w * 0.18f, h * 0.36f + dy),
                    size = Size(w * 0.52f, h * 0.34f)
                )
                // Textured wool tufts along upper sunlit ridge
                drawCircle(AnimalMilkCream, w * 0.12f, Offset(w * 0.32f, h * 0.44f + dy))
                drawCircle(AnimalMilkCream, w * 0.13f, Offset(w * 0.46f, h * 0.42f + dy))
                drawCircle(AnimalFeatherCream, w * 0.11f, Offset(w * 0.58f, h * 0.47f + dy))
                // Suffolk dark head & drooping ears
                drawOval(AnimalSpotCharcoal, Offset(w * 0.62f, h * 0.36f + dy), Size(w * 0.22f, h * 0.22f))
                drawOval(AnimalSpotCharcoal, Offset(w * 0.57f, h * 0.40f + dy), Size(w * 0.09f, h * 0.13f))
                drawCircle(AnimalMilkCream.copy(alpha = 0.85f), w * 0.022f, Offset(w * 0.74f, h * 0.44f + dy))
            }
            AnimalSpecies.BEES -> {
                // Realistic stacked wooden Langstroth apiary hive boxes
                drawRoundRect(
                    color = com.example.ui.theme.AnimalHiveRoof,
                    topLeft = Offset(w * 0.24f, h * 0.72f),
                    size = Size(w * 0.52f, h * 0.08f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                // Lower brood box
                drawRoundRect(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(com.example.ui.theme.AnimalHiveWood, com.example.ui.theme.WorldHudMuted),
                        startX = w * 0.26f,
                        endX = w * 0.74f
                    ),
                    topLeft = Offset(w * 0.26f, h * 0.50f),
                    size = Size(w * 0.48f, h * 0.23f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
                // Upper honey super box
                drawRoundRect(
                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(AnimalMilkCream, com.example.ui.theme.AnimalHiveWood),
                        startX = w * 0.26f,
                        endX = w * 0.74f
                    ),
                    topLeft = Offset(w * 0.26f, h * 0.30f),
                    size = Size(w * 0.48f, h * 0.19f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
                // Weathered telescoping metal-clad roof lid
                drawRoundRect(
                    color = com.example.ui.theme.AnimalHiveRoof,
                    topLeft = Offset(w * 0.22f, h * 0.23f),
                    size = Size(w * 0.56f, h * 0.09f),
                    cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                )
                // Dark hive entrance slot + handhold recessed notch
                drawRect(AnimalSpotCharcoal, Offset(w * 0.38f, h * 0.68f), Size(w * 0.24f, h * 0.05f))
                drawRect(com.example.ui.theme.AnimalHiveRoof.copy(alpha = 0.45f), Offset(w * 0.42f, h * 0.38f), Size(w * 0.16f, h * 0.035f))
                // Small realistic honeybees hovering near entrance
                drawOval(AnimalHoneyAmber, Offset(w * 0.16f, h * 0.42f + dy * 2f), Size(w * 0.07f, h * 0.045f))
                drawOval(AnimalHoneyAmber, Offset(w * 0.78f, h * 0.36f - dy * 2f), Size(w * 0.065f, h * 0.042f))
            }
            AnimalSpecies.PIG -> {
                // Sturdy trotter legs
                drawLine(AnimalPigSnout, Offset(w * 0.28f, h * 0.66f), Offset(w * 0.28f, h * 0.81f), w * 0.052f, StrokeCap.Round)
                drawLine(AnimalPigSnout, Offset(w * 0.58f, h * 0.66f), Offset(w * 0.58f, h * 0.81f), w * 0.052f, StrokeCap.Round)
                // Grounded shaded rosy-earth body
                drawOval(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(AnimalPigRosy, AnimalPigSnout),
                        startY = h * 0.36f,
                        endY = h * 0.74f
                    ),
                    topLeft = Offset(w * 0.16f, h * 0.38f + dy),
                    size = Size(w * 0.56f, h * 0.35f)
                )
                // Head & snout
                drawOval(AnimalPigRosy, Offset(w * 0.58f, h * 0.36f + dy), Size(w * 0.24f, h * 0.25f))
                drawOval(AnimalPigSnout, Offset(w * 0.76f, h * 0.45f + dy), Size(w * 0.12f, h * 0.10f))
                // Folded ears & dark eye
                drawOval(AnimalPigSnout, Offset(w * 0.60f, h * 0.33f + dy), Size(w * 0.10f, h * 0.09f))
                drawCircle(AnimalSpotCharcoal, w * 0.024f, Offset(w * 0.71f, h * 0.43f + dy))
            }
        }

        if (isReady) {
            drawSparkle(Offset(w * 0.16f, h * 0.20f), w * 0.065f, farmColors.ripeShimmer)
            drawSparkle(Offset(w * 0.84f, h * 0.22f), w * 0.055f, farmColors.ripeShimmer)
        }
    }
}

@Composable
fun GoodBadgeIcon(
    good: FarmGood,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val bgColor = when (good) {
        FarmGood.WHEAT -> CropWheatGold.copy(alpha = 0.22f)
        FarmGood.CARROT -> CropCarrotOrange.copy(alpha = 0.20f)
        FarmGood.STRAWBERRY -> CropBerryRuby.copy(alpha = 0.18f)
        FarmGood.CORN -> CropCornYellow.copy(alpha = 0.24f)
        FarmGood.SUNFLOWER -> CropSunflowerPetal.copy(alpha = 0.24f)
        FarmGood.PUMPKIN -> CropPumpkinOrange.copy(alpha = 0.22f)
        FarmGood.EGG -> AnimalFeatherCream
        FarmGood.MILK -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        FarmGood.WOOL -> MaterialTheme.colorScheme.surfaceVariant
        FarmGood.HONEY -> AnimalHoneyAmber.copy(alpha = 0.22f)
        FarmGood.TRUFFLE -> AnimalTruffleBrown.copy(alpha = 0.20f)
    }

    Box(
        modifier = modifier
            .size(size)
            .background(bgColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.68f)) {
            val w = this.size.width
            val h = this.size.height
            when (good) {
                FarmGood.WHEAT -> {
                    drawLine(CropWheatShade, Offset(w * 0.5f, h * 0.9f), Offset(w * 0.5f, h * 0.15f), w * 0.12f, StrokeCap.Round)
                    drawOval(CropWheatGold, Offset(w * 0.22f, h * 0.15f), Size(w * 0.56f, h * 0.45f))
                }
                FarmGood.CARROT -> {
                    drawLine(CropStemGreen, Offset(w * 0.5f, h * 0.3f), Offset(w * 0.35f, h * 0.1f), w * 0.1f, StrokeCap.Round)
                    drawLine(CropSproutGreen, Offset(w * 0.5f, h * 0.3f), Offset(w * 0.65f, h * 0.1f), w * 0.1f, StrokeCap.Round)
                    val p = Path().apply {
                        moveTo(w * 0.24f, h * 0.30f)
                        lineTo(w * 0.76f, h * 0.30f)
                        lineTo(w * 0.50f, h * 0.92f)
                        close()
                    }
                    drawPath(p, CropCarrotOrange)
                }
                FarmGood.STRAWBERRY -> {
                    drawCircle(CropBerryRuby, w * 0.34f, Offset(w * 0.5f, h * 0.56f))
                    drawOval(CropStemGreen, Offset(w * 0.28f, h * 0.16f), Size(w * 0.44f, h * 0.18f))
                }
                FarmGood.CORN -> {
                    drawRoundRect(CropCornYellow, Offset(w * 0.28f, h * 0.12f), Size(w * 0.44f, h * 0.74f), CornerRadius(w * 0.22f, w * 0.22f))
                    drawLine(CropStemGreen, Offset(w * 0.24f, h * 0.84f), Offset(w * 0.18f, h * 0.45f), w * 0.1f, StrokeCap.Round)
                    drawLine(CropStemGreen, Offset(w * 0.76f, h * 0.84f), Offset(w * 0.82f, h * 0.45f), w * 0.1f, StrokeCap.Round)
                }
                FarmGood.SUNFLOWER -> {
                    drawCircle(CropSunflowerPetal, w * 0.42f, Offset(w * 0.5f, h * 0.5f))
                    drawCircle(CropSunflowerCenter, w * 0.22f, Offset(w * 0.5f, h * 0.5f))
                }
                FarmGood.PUMPKIN -> {
                    drawLine(CropStemGreen, Offset(w * 0.5f, h * 0.28f), Offset(w * 0.56f, h * 0.12f), w * 0.11f, StrokeCap.Round)
                    drawOval(CropPumpkinOrange, Offset(w * 0.10f, h * 0.28f), Size(w * 0.80f, h * 0.60f))
                }
                FarmGood.EGG -> {
                    drawOval(AnimalMilkCream, Offset(w * 0.20f, h * 0.12f), Size(w * 0.60f, h * 0.76f))
                    drawOval(CropWheatShade.copy(alpha = 0.35f), Offset(w * 0.20f, h * 0.12f), Size(w * 0.60f, h * 0.76f), style = Stroke(width = w * 0.07f))
                }
                FarmGood.MILK -> {
                    drawRoundRect(AnimalFeatherCream, Offset(w * 0.26f, h * 0.30f), Size(w * 0.48f, h * 0.60f), CornerRadius(w * 0.12f, w * 0.12f))
                    drawRect(AnimalCombRed, Offset(w * 0.34f, h * 0.14f), Size(w * 0.32f, h * 0.16f))
                }
                FarmGood.WOOL -> {
                    drawCircle(AnimalFeatherCream, w * 0.34f, Offset(w * 0.5f, h * 0.5f))
                    drawCircle(AnimalSpotCharcoal.copy(alpha = 0.25f), w * 0.34f, Offset(w * 0.5f, h * 0.5f), style = Stroke(w * 0.06f))
                }
                FarmGood.HONEY -> {
                    drawRoundRect(AnimalHoneyAmber, Offset(w * 0.20f, h * 0.28f), Size(w * 0.60f, h * 0.60f), CornerRadius(w * 0.16f, w * 0.16f))
                    drawRoundRect(CropWheatShade, Offset(w * 0.28f, h * 0.14f), Size(w * 0.44f, h * 0.14f), CornerRadius(w * 0.06f, w * 0.06f))
                }
                FarmGood.TRUFFLE -> {
                    drawCircle(AnimalTruffleBrown, w * 0.34f, Offset(w * 0.50f, h * 0.54f))
                    drawCircle(AnimalSpotCharcoal.copy(alpha = 0.45f), w * 0.12f, Offset(w * 0.42f, h * 0.46f))
                }
            }
        }
    }
}
