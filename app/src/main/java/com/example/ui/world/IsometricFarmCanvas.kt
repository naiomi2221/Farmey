package com.example.ui.world

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import com.example.data.ActiveCraft
import com.example.data.AnimalSpecies
import com.example.data.CropType
import com.example.data.FarmAnimal
import com.example.data.FarmPlot
import com.example.data.FarmProgression
import com.example.data.FarmSnapshot
import com.example.data.WorkshopType
import com.example.ui.farm.FloatingBurst
import com.example.ui.theme.AnimalCombRed
import com.example.ui.theme.AnimalFeatherCream
import com.example.ui.theme.AnimalFeatherRusset
import com.example.ui.theme.AnimalHiveRoof
import com.example.ui.theme.AnimalHiveWood
import com.example.ui.theme.AnimalHoneyAmber
import com.example.ui.theme.AnimalMilkCream
import com.example.ui.theme.AnimalPigRosy
import com.example.ui.theme.AnimalPigSnout
import com.example.ui.theme.AnimalSpotCharcoal
import com.example.ui.theme.BuildingWoodDark
import com.example.ui.theme.BuildingWoodWarm
import com.example.ui.theme.CoastalGrassDeep
import com.example.ui.theme.CoastalGrassMid
import com.example.ui.theme.CountryHudEmerald
import com.example.ui.theme.CountryHudGold
import com.example.ui.theme.CountryHudInk
import com.example.ui.theme.CountryHudIvory
import com.example.ui.theme.CountryHudSkyBlue
import com.example.ui.theme.CountryHudWoodBorder
import com.example.ui.theme.CropBerryHighlight
import com.example.ui.theme.CropBerryRuby
import com.example.ui.theme.CropCarrotOrange
import com.example.ui.theme.CropCarrotShade
import com.example.ui.theme.CropCornTassel
import com.example.ui.theme.CropCornYellow
import com.example.ui.theme.CropLeafDark
import com.example.ui.theme.CropPumpkinOrange
import com.example.ui.theme.CropPumpkinShade
import com.example.ui.theme.CropSproutGreen
import com.example.ui.theme.CropStemGreen
import com.example.ui.theme.CropSunflowerCenter
import com.example.ui.theme.CropSunflowerPetal
import com.example.ui.theme.CropWheatGold
import com.example.ui.theme.CropWheatLight
import com.example.ui.theme.CropWheatShade
import com.example.ui.theme.DewBlueLight
import com.example.ui.theme.RipeShimmerLight
import com.example.ui.theme.SoilDryDeep
import com.example.ui.theme.SoilDryHighlight
import com.example.ui.theme.SoilDryLight
import com.example.ui.theme.SoilWetDeep
import com.example.ui.theme.SoilWetHighlight
import com.example.ui.theme.SoilWetLight
import com.example.ui.theme.WorldShadowOlive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun IsometricFarmCanvas(
    snapshot: FarmSnapshot,
    nowMs: Long,
    panOffset: Offset,
    zoomScale: Float,
    selectedPlotIndex: Int?,
    readyOrdersCount: Int,
    wellReady: Boolean,
    wellCooldownSec: Int,
    activeCrafts: List<ActiveCraft>,
    bursts: List<FloatingBurst>,
    onTransform: (panDelta: Offset, zoomFactor: Float) -> Unit,
    onWorldTap: (WorldTapTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "country_escape_motion")
    val windSway by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wind"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val bladeAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "windmill_blades"
    )
    val steamPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "oven_steam"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waves"
    )

    val plotsByIndex = snapshot.plots.associateBy { it.plotIndex.toInt() }
    val unlockedCount = snapshot.profile.unlockedPlots.toInt()
        .coerceIn(FarmProgression.STARTING_PLOTS, FarmProgression.TOTAL_PLOTS)
    val barnItemCount = snapshot.inventory.values.sum()

    val windmillCrafts = activeCrafts.filter { it.recipe.workshop == WorkshopType.WINDMILL }
    val ovenCrafts = activeCrafts.filter { it.recipe.workshop == WorkshopType.PASTRY_OVEN }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("isometric_farm_canvas")
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(pan, zoom)
                }
            }
            .pointerInput(snapshot.animals, panOffset, zoomScale) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val layout = CountryEscapeLayout.forCanvas(w, h)
                    val pivot = Offset(w * 0.5f, h * 0.5f)
                    val worldPt = Offset(
                        x = (tapOffset.x - pivot.x - panOffset.x) / zoomScale + pivot.x,
                        y = (tapOffset.y - pivot.y - panOffset.y) / zoomScale + pivot.y
                    )

                    // 1. Live pasture animals
                    val hitAnimal = snapshot.animals.indices.reversed().firstNotNullOfOrNull { idx ->
                        val spot = layout.animalSpot(idx)
                        if (hypot(worldPt.x - spot.x, worldPt.y - spot.y) <= layout.animalHitRadius) {
                            idx to snapshot.animals[idx]
                        } else null
                    }
                    if (hitAnimal != null) {
                        onWorldTap(WorldTapTarget.Animal(hitAnimal.second.id, hitAnimal.first))
                        return@detectTapGestures
                    }

                    // 2. Central 3x3 raised soil plots
                    val hitPlot = layout.hitTestPlot(worldPt)
                    if (hitPlot != null) {
                        onWorldTap(WorldTapTarget.Plot(hitPlot))
                        return@detectTapGestures
                    }

                    // 3. Stone Water Well
                    if (hypot(worldPt.x - layout.waterWellAnchor.x, worldPt.y - layout.waterWellAnchor.y) <= layout.smallStationHitRadius) {
                        onWorldTap(WorldTapTarget.WaterWell)
                        return@detectTapGestures
                    }

                    // 4. Spinning Windmill Workshop
                    if (hypot(worldPt.x - layout.windmillAnchor.x, worldPt.y - layout.windmillAnchor.y) <= layout.buildingHitRadius) {
                        onWorldTap(WorldTapTarget.Workshop(WorkshopType.WINDMILL))
                        return@detectTapGestures
                    }

                    // 5. Stone Pastry Oven Workshop
                    if (hypot(worldPt.x - layout.pastryOvenAnchor.x, worldPt.y - layout.pastryOvenAnchor.y) <= layout.buildingHitRadius) {
                        onWorldTap(WorldTapTarget.Workshop(WorkshopType.PASTRY_OVEN))
                        return@detectTapGestures
                    }

                    // 6. Red Barn & Silo
                    if (hypot(worldPt.x - layout.barnAnchor.x, worldPt.y - layout.barnAnchor.y) <= layout.buildingHitRadius) {
                        onWorldTap(WorldTapTarget.Barn)
                        return@detectTapGestures
                    }

                    // 7. Wooden Farm Order Board
                    if (hypot(worldPt.x - layout.orderBoardAnchor.x, worldPt.y - layout.orderBoardAnchor.y) <= layout.smallStationHitRadius) {
                        onWorldTap(WorldTapTarget.OrderBoard)
                        return@detectTapGestures
                    }

                    // 8. Roadside Farmstand
                    if (hypot(worldPt.x - layout.farmstandAnchor.x, worldPt.y - layout.farmstandAnchor.y) <= layout.buildingHitRadius) {
                        onWorldTap(WorldTapTarget.MarketStand)
                        return@detectTapGestures
                    }

                    onWorldTap(WorldTapTarget.EmptyGround)
                }
            }
    ) {
        val layout = CountryEscapeLayout.forCanvas(size.width, size.height)
        val pivot = Offset(size.width * 0.5f, size.height * 0.5f)

        withTransform({
            translate(left = panOffset.x, top = panOffset.y)
            scale(scaleX = zoomScale, scaleY = zoomScale, pivot = pivot)
        }) {
            // 1. Sunlit Coastal Valley, Cove, Pier, Paths, Pasture Fence & Orchard Trees
            drawCoastalTerrain(
                layout = layout,
                wavePhase = wavePhase,
                windSway = windSway
            )

            // 2. Back-row Country Escape Homestead Buildings
            drawRedBarnAndSilo(
                anchor = layout.barnAnchor,
                unit = layout.tileHalfW,
                barnItemCount = barnItemCount,
                textMeasurer = textMeasurer
            )
            drawSpinningWindmill(
                anchor = layout.windmillAnchor,
                unit = layout.tileHalfW,
                bladeAngleDeg = bladeAngle,
                activeCount = windmillCrafts.size,
                readyCount = windmillCrafts.count { it.isReady(nowMs) },
                pulse = glowPulse,
                textMeasurer = textMeasurer
            )
            drawPastryOven(
                anchor = layout.pastryOvenAnchor,
                unit = layout.tileHalfW,
                steamPhase = steamPhase,
                activeCount = ovenCrafts.size,
                readyCount = ovenCrafts.count { it.isReady(nowMs) },
                pulse = glowPulse,
                textMeasurer = textMeasurer
            )

            // 3. Grazing Livestock in the Fenced Pasture Corral
            val animalScale = (layout.tileHalfW * 0.44f).coerceIn(20f, 38f)
            snapshot.animals.forEachIndexed { idx, animal ->
                drawPastureLivestock(
                    animal = animal,
                    center = layout.animalSpot(idx),
                    scale = animalScale,
                    sway = windSway,
                    nowMs = nowMs,
                    pulse = glowPulse
                )
            }

            // 4. Mid-flank Interactive Stations (Stone Water Well + Farm Order Board)
            drawStoneWaterWell(
                anchor = layout.waterWellAnchor,
                unit = layout.tileHalfW,
                wellReady = wellReady,
                cooldownSec = wellCooldownSec,
                pulse = glowPulse,
                textMeasurer = textMeasurer
            )
            drawFarmOrderBoard(
                anchor = layout.orderBoardAnchor,
                unit = layout.tileHalfW,
                readyOrdersCount = readyOrdersCount,
                pulse = glowPulse,
                textMeasurer = textMeasurer
            )

            // 5. Central 3x3 Raised Isometric Soil Plots & Crops
            val nextUnlockCost = FarmProgression.costToUnlockPlot(unlockedCount)
            for (row in 0 until 3) {
                for (col in 0 until 3) {
                    val plotIndex = row * 3 + col
                    val plot = plotsByIndex[plotIndex]
                    val isUnlocked = plotIndex < unlockedCount && plot != null
                    val isNextUnlock = plotIndex == unlockedCount
                    val isSelected = selectedPlotIndex == plotIndex

                    if (isUnlocked && plot != null) {
                        drawRaisedFarmPlot(
                            layout = layout,
                            col = col,
                            row = row,
                            plot = plot,
                            isSelected = isSelected,
                            nowMs = nowMs,
                            windSway = windSway,
                            pulse = glowPulse,
                            textMeasurer = textMeasurer
                        )
                    } else {
                        drawLockedWildPlot(
                            layout = layout,
                            col = col,
                            row = row,
                            isNextUnlock = isNextUnlock,
                            unlockCost = nextUnlockCost,
                            canAfford = snapshot.profile.coins >= nextUnlockCost,
                            textMeasurer = textMeasurer
                        )
                    }
                }
            }

            // 6. Front-lane Roadside Farmstand
            drawRoadsideFarmstand(
                anchor = layout.farmstandAnchor,
                unit = layout.tileHalfW,
                textMeasurer = textMeasurer
            )

            // 7. Rising Floating Reward Popups ("+2 Wheat", "+5 Water", "+58c")
            bursts.forEach { burst ->
                val ageFraction = ((nowMs - burst.createdAtMs).coerceAtLeast(0L) / 1800f).coerceIn(0f, 1f)
                val basePos = layout.burstAnchor(burst.anchorKey)
                val floatPos = basePos - Offset(0f, ageFraction * 44f)
                drawCountryPin(
                    textMeasurer = textMeasurer,
                    text = burst.label,
                    center = floatPos,
                    accentColor = if (burst.isWater) CountryHudSkyBlue else CountryHudGold,
                    borderColor = Color.White,
                    textColor = if (burst.isWater) Color.White else CountryHudInk
                )
            }
        }
    }
}

private fun DrawScope.drawRaisedFarmPlot(
    layout: CountryEscapeLayout,
    col: Int,
    row: Int,
    plot: FarmPlot,
    isSelected: Boolean,
    nowMs: Long,
    windSway: Float,
    pulse: Float,
    textMeasurer: TextMeasurer
) {
    val quad = layout.plotQuad(col, row, scale = 0.88f)
    val center = layout.plotCenter(col, row)
    val progress = plot.growthProgress(nowMs)
    val isReady = plot.isReady(nowMs)
    val bedDepth = layout.tileHalfH * 0.24f

    // 3D Raised Timber Skirt (left & right lower bevels)
    val leftSkirt = Path().apply {
        moveTo(quad[3].x, quad[3].y)
        lineTo(quad[2].x, quad[2].y)
        lineTo(quad[2].x, quad[2].y + bedDepth)
        lineTo(quad[3].x, quad[3].y + bedDepth)
        close()
    }
    val rightSkirt = Path().apply {
        moveTo(quad[2].x, quad[2].y)
        lineTo(quad[1].x, quad[1].y)
        lineTo(quad[1].x, quad[1].y + bedDepth)
        lineTo(quad[2].x, quad[2].y + bedDepth)
        close()
    }
    drawPath(leftSkirt, BuildingWoodWarm)
    drawPath(rightSkirt, BuildingWoodDark)

    // Tilled loam top surface
    val soilBrush = Brush.linearGradient(
        colors = if (plot.watered) {
            listOf(SoilWetHighlight, SoilWetLight, SoilWetDeep)
        } else {
            listOf(SoilDryHighlight, SoilDryLight, SoilDryDeep)
        },
        start = quad[0],
        end = quad[2]
    )
    drawDiamondFill(quad, soilBrush)

    // Plowed soil ridges parallel to isometric top-left edge
    for (r in 1..4) {
        val f = r / 5f
        val start = Offset(
            x = quad[0].x + (quad[3].x - quad[0].x) * f,
            y = quad[0].y + (quad[3].y - quad[0].y) * f
        )
        val end = Offset(
            x = quad[1].x + (quad[2].x - quad[1].x) * f,
            y = quad[1].y + (quad[2].y - quad[1].y) * f
        )
        drawLine(
            color = if (plot.watered) SoilWetDeep.copy(alpha = 0.7f) else SoilDryDeep.copy(alpha = 0.55f),
            start = start,
            end = end,
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }

    // Selection glow / ready golden rim / watered dew rim
    val borderColor = when {
        isSelected -> Color.White
        isReady -> RipeShimmerLight
        plot.watered -> DewBlueLight
        else -> BuildingWoodDark
    }
    drawDiamondStroke(quad, borderColor, width = if (isSelected || isReady) 3.4f else 1.8f)

    // Multi-row botanical crops
    if (plot.crop != CropType.NONE) {
        val unit = (layout.tileHalfW * 0.23f).coerceIn(11f, 22f)
        val spots = listOf(
            Offset(0f, -layout.tileHalfH * 0.34f),
            Offset(-layout.tileHalfW * 0.32f, 0f),
            Offset(layout.tileHalfW * 0.32f, 0f),
            Offset(0f, layout.tileHalfH * 0.28f)
        )
        spots.forEachIndexed { idx, delta ->
            drawCountryCrop(
                crop = plot.crop,
                base = center + delta,
                unit = unit,
                progress = progress,
                sway = windSway * (1.8f + (idx % 2) * 0.6f)
            )
        }

        if (isReady) {
            drawCountryPin(
                textMeasurer = textMeasurer,
                text = "Harvest",
                center = center - Offset(0f, layout.tileHalfH * 0.92f + pulse * 4f),
                accentColor = CountryHudGold,
                borderColor = Color.White,
                textColor = CountryHudInk
            )
        } else {
            val rem = plot.remainingSeconds(nowMs)
            drawCountryPin(
                textMeasurer = textMeasurer,
                text = if (plot.watered) "${rem}s • 2×" else "${rem}s",
                center = center + Offset(0f, layout.tileHalfH * 0.58f),
                accentColor = if (plot.watered) CountryHudSkyBlue else CountryHudIvory,
                borderColor = if (plot.watered) Color.White else CountryHudWoodBorder,
                textColor = if (plot.watered) Color.White else CountryHudInk
            )
        }
    } else if (isSelected) {
        drawCountryPin(
            textMeasurer = textMeasurer,
            text = "Pick Seed",
            center = center - Offset(0f, layout.tileHalfH * 0.65f + pulse * 3f),
            accentColor = CountryHudEmerald,
            borderColor = Color.White,
            textColor = Color.White
        )
    }
}

private fun DrawScope.drawLockedWildPlot(
    layout: CountryEscapeLayout,
    col: Int,
    row: Int,
    isNextUnlock: Boolean,
    unlockCost: Long,
    canAfford: Boolean,
    textMeasurer: TextMeasurer
) {
    val quad = layout.plotQuad(col, row, scale = 0.86f)
    val center = layout.plotCenter(col, row)

    drawDiamondFill(
        quad,
        Brush.verticalGradient(
            listOf(
                CoastalGrassMid.copy(alpha = 0.65f),
                CoastalGrassDeep.copy(alpha = 0.55f)
            )
        )
    )
    drawDiamondStroke(
        quad,
        color = if (isNextUnlock) CountryHudGold else CoastalGrassDeep.copy(alpha = 0.45f),
        width = if (isNextUnlock) 2.6f else 1.4f
    )
    // Corner wooden survey stakes
    quad.forEach { corner ->
        drawLine(BuildingWoodDark, corner, corner - Offset(0f, 8f), 2.8f, StrokeCap.Round)
    }
    if (isNextUnlock) {
        drawCountryPin(
            textMeasurer = textMeasurer,
            text = "Expand • ${unlockCost}c",
            center = center,
            accentColor = if (canAfford) CountryHudGold else CountryHudIvory,
            borderColor = CountryHudWoodBorder,
            textColor = CountryHudInk
        )
    }
}

private fun DrawScope.drawCountryCrop(
    crop: CropType,
    base: Offset,
    unit: Float,
    progress: Float,
    sway: Float
) {
    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.28f),
        topLeft = Offset(base.x - unit * 0.36f, base.y - unit * 0.10f),
        size = Size(unit * 0.85f, unit * 0.28f)
    )
    if (progress < 0.35f) {
        drawLine(CropStemGreen, base, base + Offset(sway * 0.3f, -unit * 0.55f), unit * 0.15f, StrokeCap.Round)
        drawOval(CropSproutGreen, Offset(base.x - unit * 0.30f + sway * 0.3f, base.y - unit * 0.68f), Size(unit * 0.32f, unit * 0.17f))
        drawOval(CropStemGreen, Offset(base.x + sway * 0.3f, base.y - unit * 0.70f), Size(unit * 0.32f, unit * 0.17f))
        return
    }
    if (progress < 0.98f) {
        drawCircle(CropLeafDark, unit * 0.34f, base + Offset(-unit * 0.12f, -unit * 0.36f))
        drawCircle(CropStemGreen, unit * 0.34f, base + Offset(unit * 0.16f + sway * 0.3f, -unit * 0.48f))
        drawCircle(CropSproutGreen, unit * 0.26f, base + Offset(sway * 0.45f, -unit * 0.64f))
        return
    }

    when (crop) {
        CropType.WHEAT -> {
            listOf(-0.22f, 0f, 0.22f).forEachIndexed { idx, ox ->
                val start = base + Offset(ox * unit, 0f)
                val tip = start + Offset(sway * (0.8f + idx * 0.15f), -unit * 1.25f)
                drawLine(CropWheatShade, start, tip, unit * 0.13f, StrokeCap.Round)
                drawOval(
                    brush = Brush.linearGradient(listOf(CropWheatLight, CropWheatGold, CropWheatShade)),
                    topLeft = Offset(tip.x - unit * 0.16f, tip.y - unit * 0.10f),
                    size = Size(unit * 0.32f, unit * 0.58f)
                )
            }
        }
        CropType.CARROT -> {
            drawOval(CropCarrotShade, Offset(base.x - unit * 0.26f, base.y - unit * 0.20f), Size(unit * 0.52f, unit * 0.28f))
            drawOval(CropCarrotOrange, Offset(base.x - unit * 0.22f, base.y - unit * 0.24f), Size(unit * 0.42f, unit * 0.24f))
            drawLine(CropLeafDark, base + Offset(0f, -unit * 0.20f), base + Offset(-unit * 0.32f + sway * 0.6f, -unit * 0.92f), unit * 0.14f, StrokeCap.Round)
            drawLine(CropSproutGreen, base + Offset(0f, -unit * 0.20f), base + Offset(sway * 0.7f, -unit * 1.05f), unit * 0.15f, StrokeCap.Round)
            drawLine(CropStemGreen, base + Offset(0f, -unit * 0.20f), base + Offset(unit * 0.30f + sway * 0.6f, -unit * 0.90f), unit * 0.13f, StrokeCap.Round)
        }
        CropType.STRAWBERRY -> {
            drawCircle(CropLeafDark, unit * 0.42f, base + Offset(0f, -unit * 0.34f))
            drawCircle(CropStemGreen, unit * 0.34f, base + Offset(-unit * 0.16f, -unit * 0.44f))
            drawCircle(CropSproutGreen, unit * 0.28f, base + Offset(unit * 0.16f, -unit * 0.48f))
            drawCircle(CropBerryRuby, unit * 0.19f, base + Offset(-unit * 0.20f, -unit * 0.28f))
            drawCircle(CropBerryHighlight, unit * 0.08f, base + Offset(-unit * 0.24f, -unit * 0.32f))
            drawCircle(CropBerryRuby, unit * 0.18f, base + Offset(unit * 0.20f, -unit * 0.34f))
        }
        CropType.CORN -> {
            val top = base + Offset(sway * 0.85f, -unit * 1.48f)
            drawLine(CropLeafDark, base, top, unit * 0.18f, StrokeCap.Round)
            drawLine(CropStemGreen, base + Offset(0f, -unit * 0.45f), base + Offset(-unit * 0.44f, -unit * 0.72f), unit * 0.13f, StrokeCap.Round)
            drawLine(CropSproutGreen, base + Offset(0f, -unit * 0.65f), base + Offset(unit * 0.42f, -unit * 0.92f), unit * 0.13f, StrokeCap.Round)
            drawRoundRect(
                color = CropCornYellow,
                topLeft = Offset(base.x + sway * 0.4f - unit * 0.14f, base.y - unit * 1.12f),
                size = Size(unit * 0.28f, unit * 0.54f),
                cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
            )
            drawLine(CropCornTassel, top, top + Offset(unit * 0.14f, -unit * 0.20f), unit * 0.08f, StrokeCap.Round)
        }
        CropType.SUNFLOWER -> {
            val head = base + Offset(sway * 0.8f, -unit * 1.32f)
            drawLine(CropLeafDark, base, head, unit * 0.16f, StrokeCap.Round)
            drawOval(CropStemGreen, Offset(base.x - unit * 0.36f, base.y - unit * 0.78f), Size(unit * 0.34f, unit * 0.18f))
            for (i in 0 until 10) {
                val angle = (2.0 * PI * i / 10.0).toFloat()
                drawCircle(CropSunflowerPetal, unit * 0.15f, head + Offset(cos(angle) * unit * 0.30f, sin(angle) * unit * 0.30f))
            }
            drawCircle(CropSunflowerCenter, unit * 0.23f, head)
        }
        CropType.PUMPKIN -> {
            drawCircle(CropLeafDark, unit * 0.34f, base + Offset(-unit * 0.32f, -unit * 0.32f))
            drawCircle(CropStemGreen, unit * 0.28f, base + Offset(unit * 0.34f, -unit * 0.28f))
            drawOval(CropPumpkinShade, Offset(base.x - unit * 0.42f, base.y - unit * 0.56f), Size(unit * 0.84f, unit * 0.58f))
            drawOval(CropPumpkinOrange, Offset(base.x - unit * 0.32f, base.y - unit * 0.60f), Size(unit * 0.60f, unit * 0.56f))
            drawLine(CropLeafDark, base + Offset(0f, -unit * 0.56f), base + Offset(unit * 0.08f, -unit * 0.76f), unit * 0.12f, StrokeCap.Round)
        }
        CropType.NONE -> Unit
    }
}

private fun DrawScope.drawPastureLivestock(
    animal: FarmAnimal,
    center: Offset,
    scale: Float,
    sway: Float,
    nowMs: Long,
    pulse: Float
) {
    val ready = animal.isReady(nowMs)
    val breath = sway * 1.4f

    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.32f),
        topLeft = Offset(center.x - scale * 0.44f, center.y - scale * 0.04f),
        size = Size(scale * 1.10f, scale * 0.34f)
    )

    when (animal.animalSpecies) {
        AnimalSpecies.HEN -> {
            drawOval(AnimalFeatherRusset, Offset(center.x - scale * 0.34f, center.y - scale * 0.44f + breath), Size(scale * 0.68f, scale * 0.42f))
            drawOval(AnimalFeatherCream.copy(alpha = 0.8f), Offset(center.x - scale * 0.22f, center.y - scale * 0.40f + breath), Size(scale * 0.40f, scale * 0.26f))
            drawCircle(AnimalFeatherRusset, scale * 0.16f, Offset(center.x + scale * 0.26f, center.y - scale * 0.46f + breath))
            drawCircle(AnimalCombRed, scale * 0.075f, Offset(center.x + scale * 0.28f, center.y - scale * 0.60f + breath))
        }
        AnimalSpecies.COW -> {
            drawLine(AnimalSpotCharcoal, Offset(center.x - scale * 0.34f, center.y - scale * 0.10f), Offset(center.x - scale * 0.34f, center.y + scale * 0.18f), 3.4f, StrokeCap.Round)
            drawLine(AnimalSpotCharcoal, Offset(center.x + scale * 0.28f, center.y - scale * 0.10f), Offset(center.x + scale * 0.28f, center.y + scale * 0.18f), 3.4f, StrokeCap.Round)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(AnimalMilkCream, AnimalFeatherCream)),
                topLeft = Offset(center.x - scale * 0.56f, center.y - scale * 0.58f + breath),
                size = Size(scale * 1.02f, scale * 0.54f),
                cornerRadius = CornerRadius(scale * 0.18f, scale * 0.18f)
            )
            drawOval(AnimalSpotCharcoal, Offset(center.x - scale * 0.34f, center.y - scale * 0.54f + breath), Size(scale * 0.34f, scale * 0.28f))
            drawOval(AnimalSpotCharcoal, Offset(center.x + scale * 0.04f, center.y - scale * 0.38f + breath), Size(scale * 0.26f, scale * 0.22f))
            drawOval(AnimalFeatherCream, Offset(center.x + scale * 0.34f, center.y - scale * 0.54f + breath), Size(scale * 0.32f, scale * 0.26f))
            drawOval(AnimalPigRosy, Offset(center.x + scale * 0.54f, center.y - scale * 0.44f + breath), Size(scale * 0.16f, scale * 0.14f))
        }
        AnimalSpecies.SHEEP -> {
            drawLine(AnimalSpotCharcoal, Offset(center.x - scale * 0.22f, center.y - scale * 0.10f), Offset(center.x - scale * 0.22f, center.y + scale * 0.14f), 3f, StrokeCap.Round)
            drawLine(AnimalSpotCharcoal, Offset(center.x + scale * 0.20f, center.y - scale * 0.10f), Offset(center.x + scale * 0.20f, center.y + scale * 0.14f), 3f, StrokeCap.Round)
            drawOval(AnimalMilkCream, Offset(center.x - scale * 0.42f, center.y - scale * 0.52f + breath), Size(scale * 0.80f, scale * 0.48f))
            drawOval(AnimalSpotCharcoal, Offset(center.x + scale * 0.30f, center.y - scale * 0.40f + breath), Size(scale * 0.22f, scale * 0.20f))
        }
        AnimalSpecies.BEES -> {
            drawRect(AnimalHiveWood, Offset(center.x - scale * 0.34f, center.y - scale * 0.58f), Size(scale * 0.68f, scale * 0.56f))
            drawRect(AnimalHiveRoof, Offset(center.x - scale * 0.40f, center.y - scale * 0.68f), Size(scale * 0.80f, scale * 0.12f))
            drawCircle(AnimalHoneyAmber, 2.8f, Offset(center.x - scale * 0.46f, center.y - scale * 0.72f + breath * 2f))
            drawCircle(AnimalHoneyAmber, 2.8f, Offset(center.x + scale * 0.44f, center.y - scale * 0.64f - breath * 2f))
        }
        AnimalSpecies.PIG -> {
            drawLine(AnimalPigSnout, Offset(center.x - scale * 0.26f, center.y - scale * 0.10f), Offset(center.x - scale * 0.26f, center.y + scale * 0.14f), 3f, StrokeCap.Round)
            drawLine(AnimalPigSnout, Offset(center.x + scale * 0.22f, center.y - scale * 0.10f), Offset(center.x + scale * 0.22f, center.y + scale * 0.14f), 3f, StrokeCap.Round)
            drawOval(AnimalPigRosy, Offset(center.x - scale * 0.46f, center.y - scale * 0.50f + breath), Size(scale * 0.88f, scale * 0.48f))
            drawOval(AnimalPigSnout, Offset(center.x + scale * 0.34f, center.y - scale * 0.36f + breath), Size(scale * 0.20f, scale * 0.16f))
        }
    }

    if (ready) {
        val badgePos = Offset(center.x, center.y - scale * 0.94f - pulse * 4f)
        drawCircle(CountryHudIvory, scale * 0.30f, badgePos)
        drawCircle(CountryHudGold, scale * 0.30f, badgePos, style = Stroke(width = 3f))
        drawCircle(CountryHudGold, scale * 0.13f, badgePos)
    }
}

private fun DrawScope.drawDiamondFill(quad: List<Offset>, brush: Brush) {
    val path = Path().apply {
        moveTo(quad[0].x, quad[0].y)
        lineTo(quad[1].x, quad[1].y)
        lineTo(quad[2].x, quad[2].y)
        lineTo(quad[3].x, quad[3].y)
        close()
    }
    drawPath(path, brush)
}

private fun DrawScope.drawDiamondStroke(quad: List<Offset>, color: Color, width: Float) {
    val path = Path().apply {
        moveTo(quad[0].x, quad[0].y)
        lineTo(quad[1].x, quad[1].y)
        lineTo(quad[2].x, quad[2].y)
        lineTo(quad[3].x, quad[3].y)
        close()
    }
    drawPath(path, color, style = Stroke(width = width))
}
