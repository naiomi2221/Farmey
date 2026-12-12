package com.example.ui.world

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AnimalMilkCream
import com.example.ui.theme.BuildingBarnRed
import com.example.ui.theme.BuildingBarnRedShade
import com.example.ui.theme.BuildingHearthGlow
import com.example.ui.theme.BuildingRoofSlate
import com.example.ui.theme.BuildingRoofTerracotta
import com.example.ui.theme.BuildingSailCream
import com.example.ui.theme.BuildingSiloMetal
import com.example.ui.theme.BuildingSiloShade
import com.example.ui.theme.BuildingStoneLight
import com.example.ui.theme.BuildingStoneShade
import com.example.ui.theme.BuildingWoodDark
import com.example.ui.theme.BuildingWoodWarm
import com.example.ui.theme.CoastalGrassBright
import com.example.ui.theme.CoastalGrassDeep
import com.example.ui.theme.CoastalGrassMid
import com.example.ui.theme.CoastalHillFar
import com.example.ui.theme.CoastalPathEdge
import com.example.ui.theme.CoastalPathLight
import com.example.ui.theme.CoastalSandShade
import com.example.ui.theme.CoastalSandWarm
import com.example.ui.theme.CoastalSeaDeep
import com.example.ui.theme.CoastalSeaFoam
import com.example.ui.theme.CoastalSeaMid
import com.example.ui.theme.CoastalSeaShallow
import com.example.ui.theme.CoastalSkyMist
import com.example.ui.theme.CoastalSkyTop
import com.example.ui.theme.CountryHudCoral
import com.example.ui.theme.CountryHudEmerald
import com.example.ui.theme.CountryHudGold
import com.example.ui.theme.CountryHudInk
import com.example.ui.theme.CountryHudIvory
import com.example.ui.theme.CountryHudSkyBlue
import com.example.ui.theme.CountryHudWoodBorder
import com.example.ui.theme.CropBerryRuby
import com.example.ui.theme.CropLeafDark
import com.example.ui.theme.CropSproutGreen
import com.example.ui.theme.CropStemGreen
import com.example.ui.theme.CropSunflowerPetal
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.WorldShadowOlive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the sunlit coastal valley terrain, sparkling turquoise cove & fishing pier,
 * winding footpaths, orchard trees, and animated 2.5D FarmVille 2: Country Escape buildings.
 */
internal fun DrawScope.drawCoastalTerrain(
    layout: CountryEscapeLayout,
    wavePhase: Float,
    windSway: Float
) {
    val w = layout.width
    val h = layout.height
    val pad = maxOf(w, h) * 0.7f

    // 1. Warm sunlit coastal meadow base spanning beyond pan bounds
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(CoastalSkyTop, CoastalSkyMist, CoastalGrassBright, CoastalGrassMid, CoastalGrassDeep),
            startY = -pad * 0.35f,
            endY = h + pad * 0.4f
        ),
        topLeft = Offset(-pad, -pad),
        size = Size(w + pad * 2f, h + pad * 2f)
    )

    // 2. Distant rolling coastal hills near the upper horizon
    val horizonY = layout.fieldOrigin.y - layout.tileHalfH * 4.5f
    drawOval(
        color = CoastalHillFar,
        topLeft = Offset(-pad * 0.4f, horizonY - layout.tileHalfH * 2.2f),
        size = Size(w * 0.95f + pad * 0.4f, layout.tileHalfH * 5.2f)
    )
    drawOval(
        color = CoastalGrassMid,
        topLeft = Offset(w * 0.25f, horizonY - layout.tileHalfH * 1.8f),
        size = Size(w * 1.1f + pad * 0.4f, layout.tileHalfH * 5.0f)
    )

    // Main sunlit meadow plateau
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(CoastalGrassBright, CoastalGrassMid, CoastalGrassDeep),
            center = layout.fieldOrigin + Offset(0f, layout.tileHalfH * 0.6f),
            radius = maxOf(w, h) * 0.85f
        ),
        topLeft = Offset(-pad, horizonY + layout.tileHalfH * 0.3f),
        size = Size(w + pad * 2f, h + pad * 1.5f)
    )

    // 3. Sparkling Turquoise Coastal Cove curving across bottom-right waterfront
    val coveCenter = layout.pierAnchor + Offset(layout.tileHalfW * 1.9f, layout.tileHalfH * 3.1f)
    val coveW = layout.tileHalfW * 9.8f
    val coveH = layout.tileHalfH * 9.2f

    // Warm sandy beach edge
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(CoastalSandWarm, CoastalSandShade),
            center = coveCenter,
            radius = coveW * 0.56f
        ),
        topLeft = Offset(coveCenter.x - coveW * 0.54f, coveCenter.y - coveH * 0.54f),
        size = Size(coveW * 1.08f, coveH * 1.08f)
    )
    // Shallow foam & turquoise water
    drawOval(
        color = CoastalSeaFoam.copy(alpha = 0.85f),
        topLeft = Offset(coveCenter.x - coveW * 0.49f, coveCenter.y - coveH * 0.49f),
        size = Size(coveW * 0.98f, coveH * 0.98f)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(CoastalSeaDeep, CoastalSeaMid, CoastalSeaShallow),
            center = coveCenter + Offset(layout.tileHalfW * 0.6f, layout.tileHalfH * 0.7f),
            radius = coveW * 0.50f
        ),
        topLeft = Offset(coveCenter.x - coveW * 0.46f, coveCenter.y - coveH * 0.46f),
        size = Size(coveW * 0.92f, coveH * 0.92f)
    )

    // Gentle animated sunlit coastal wave shimmer lines
    for (i in 0..4) {
        val wy = layout.pierAnchor.y + layout.tileHalfH * (0.4f + i * 0.72f)
        val wx = layout.pierAnchor.x + layout.tileHalfW * (0.5f + (i % 2) * 0.8f) + sin(wavePhase + i) * 7f
        drawLine(
            color = CoastalSeaFoam.copy(alpha = 0.58f),
            start = Offset(wx - 18f, wy),
            end = Offset(wx + 22f, wy),
            strokeWidth = 3f,
            cap = StrokeCap.Round
        )
    }

    // Wooden Country Escape Fishing Pier extending over the cove
    drawCoastalPier(layout.pierAnchor, layout.tileHalfW)

    // 4. Winding Warm Country Dirt Footpaths linking Barn, Windmill, Oven, Well, Orders, Farmstand
    val pathStroke = layout.tileHalfW * 0.44f
    val pathPoints = listOf(
        layout.barnAnchor + Offset(0f, layout.tileHalfH * 0.7f),
        layout.pastureCenter + Offset(0f, layout.tileHalfH * 0.7f),
        layout.pastryOvenAnchor + Offset(0f, layout.tileHalfH * 0.6f),
        layout.orderBoardAnchor + Offset(-layout.tileHalfW * 0.3f, layout.tileHalfH * 0.4f),
        layout.fieldOrigin + Offset(0f, layout.tileHalfH * 4.0f),
        layout.farmstandAnchor + Offset(0f, -layout.tileHalfH * 0.3f),
        layout.waterWellAnchor + Offset(layout.tileHalfW * 0.4f, layout.tileHalfH * 0.5f)
    )
    for (i in 0 until pathPoints.lastIndex) {
        drawLine(CoastalPathEdge, pathPoints[i], pathPoints[i + 1], strokeWidth = pathStroke + 5f, cap = StrokeCap.Round)
        drawLine(CoastalPathLight, pathPoints[i], pathPoints[i + 1], strokeWidth = pathStroke, cap = StrokeCap.Round)
    }

    // 5. Fenced Sunny Pasture Corral
    drawPastureCorral(layout)

    // 6. Sunlit Coastal Apple Trees & Wildflower Clusters framing the valley
    val treeSpots = listOf(
        layout.barnAnchor + Offset(-layout.tileHalfW * 1.45f, -layout.tileHalfH * 0.4f) to 1.05f,
        layout.barnAnchor + Offset(-layout.tileHalfW * 1.15f, layout.tileHalfH * 1.7f) to 0.88f,
        layout.windmillAnchor + Offset(-layout.tileHalfW * 1.25f, -layout.tileHalfH * 0.4f) to 0.92f,
        layout.windmillAnchor + Offset(layout.tileHalfW * 1.35f, -layout.tileHalfH * 0.35f) to 0.96f,
        layout.pastryOvenAnchor + Offset(layout.tileHalfW * 1.45f, -layout.tileHalfH * 0.3f) to 1.02f,
        layout.waterWellAnchor + Offset(-layout.tileHalfW * 1.25f, layout.tileHalfH * 1.2f) to 0.95f
    )
    treeSpots.forEachIndexed { idx, (pos, scale) ->
        drawCoastalAppleTree(pos, layout.tileHalfW * 0.46f * scale, windSway, hasApples = idx % 2 == 0)
    }

    // Wildflower meadow dots
    val flowerSpots = listOf(
        layout.waterWellAnchor + Offset(-layout.tileHalfW * 0.4f, layout.tileHalfH * 1.8f),
        layout.farmstandAnchor + Offset(-layout.tileHalfW * 1.3f, -layout.tileHalfH * 0.4f),
        layout.orderBoardAnchor + Offset(layout.tileHalfW * 0.9f, -layout.tileHalfH * 0.9f),
        layout.pastureCenter + Offset(layout.tileHalfW * 1.5f, -layout.tileHalfH * 0.5f)
    )
    flowerSpots.forEach { spot ->
        drawCircle(CropSunflowerPetal, 3.6f, spot)
        drawCircle(AnimalMilkCream, 3.0f, spot + Offset(11f, -4f))
        drawCircle(CropBerryRuby.copy(alpha = 0.85f), 2.8f, spot + Offset(5f, 7f))
    }
}

private fun DrawScope.drawCoastalPier(anchor: Offset, unit: Float) {
    val pierW = unit * 1.45f
    val pierH = unit * 0.65f
    // Water reflection shadow
    drawRoundRect(
        color = CoastalSeaDeep.copy(alpha = 0.45f),
        topLeft = Offset(anchor.x - pierW * 0.45f, anchor.y + pierH * 0.15f),
        size = Size(pierW * 1.1f, pierH * 0.95f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Wooden support pilings
    listOf(0.15f, 0.5f, 0.85f).forEach { frac ->
        val px = anchor.x - pierW * 0.4f + pierW * frac
        drawLine(BuildingWoodDark, Offset(px, anchor.y), Offset(px, anchor.y + pierH * 1.05f), strokeWidth = 6f, cap = StrokeCap.Round)
    }
    // Sun-bleached boardwalk planks
    drawRoundRect(
        color = BuildingWoodWarm,
        topLeft = Offset(anchor.x - pierW * 0.5f, anchor.y - pierH * 0.25f),
        size = Size(pierW, pierH * 0.72f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    for (p in 0..5) {
        val px = anchor.x - pierW * 0.42f + p * (pierW * 0.16f)
        drawLine(
            color = BuildingWoodDark.copy(alpha = 0.45f),
            start = Offset(px, anchor.y - pierH * 0.22f),
            end = Offset(px, anchor.y + pierH * 0.44f),
            strokeWidth = 2f
        )
    }
}

private fun DrawScope.drawPastureCorral(layout: CountryEscapeLayout) {
    val c = layout.pastureCenter
    val rw = layout.tileHalfW * 1.75f
    val rh = layout.tileHalfH * 1.25f

    // Lush sunlit clover grass pad
    drawOval(
        color = CoastalGrassBright,
        topLeft = Offset(c.x - rw, c.y - rh),
        size = Size(rw * 2f, rh * 2f)
    )
    drawOval(
        color = CoastalGrassMid.copy(alpha = 0.55f),
        topLeft = Offset(c.x - rw, c.y - rh),
        size = Size(rw * 2f, rh * 2f),
        style = Stroke(width = 3f)
    )

    // Whitewashed Country Escape split-rail timber pasture fence along upper back arc
    val posts = listOf(
        Offset(c.x - rw * 0.92f, c.y - rh * 0.25f),
        Offset(c.x - rw * 0.52f, c.y - rh * 0.86f),
        Offset(c.x, c.y - rh * 1.02f),
        Offset(c.x + rw * 0.52f, c.y - rh * 0.86f),
        Offset(c.x + rw * 0.92f, c.y - rh * 0.25f)
    )
    for (i in 0 until posts.lastIndex) {
        drawLine(BuildingStoneLight, posts[i] - Offset(0f, 12f), posts[i + 1] - Offset(0f, 12f), 3.4f, StrokeCap.Round)
        drawLine(BuildingStoneShade, posts[i] - Offset(0f, 5f), posts[i + 1] - Offset(0f, 5f), 3.0f, StrokeCap.Round)
    }
    posts.forEach { p ->
        drawLine(BuildingWoodDark, p, p - Offset(0f, 18f), 4.6f, StrokeCap.Round)
        drawLine(BuildingStoneLight, p - Offset(1f, 1f), p - Offset(1f, 17f), 2.2f, StrokeCap.Round)
    }
}

private fun DrawScope.drawCoastalAppleTree(center: Offset, radius: Float, windSway: Float, hasApples: Boolean) {
    val sway = windSway * 2.2f
    // Ground shadow
    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.28f),
        topLeft = Offset(center.x - radius * 0.85f, center.y - radius * 0.12f),
        size = Size(radius * 2.1f, radius * 0.65f)
    )
    // Trunk
    drawLine(BuildingWoodDark, center + Offset(0f, radius * 0.15f), center - Offset(0f, radius * 0.95f), radius * 0.30f, StrokeCap.Round)
    // Layered 3D foliage canopy
    drawCircle(CropLeafDark, radius * 0.86f, center + Offset(radius * 0.18f + sway, -radius * 1.10f))
    drawCircle(CropStemGreen, radius * 0.92f, center + Offset(-radius * 0.20f + sway, -radius * 1.25f))
    drawCircle(CropSproutGreen, radius * 0.72f, center + Offset(-radius * 0.12f + sway, -radius * 1.48f))
    if (hasApples) {
        drawCircle(CropBerryRuby, radius * 0.14f, center + Offset(-radius * 0.42f + sway, -radius * 1.15f))
        drawCircle(CropBerryRuby, radius * 0.14f, center + Offset(radius * 0.25f + sway, -radius * 1.38f))
        drawCircle(CropBerryRuby, radius * 0.13f, center + Offset(-radius * 0.05f + sway, -radius * 0.96f))
    }
}

/** 1. Iconic Country Escape Red Barn + Galvanized Grain Silo */
internal fun DrawScope.drawRedBarnAndSilo(
    anchor: Offset,
    unit: Float,
    barnItemCount: Long,
    textMeasurer: TextMeasurer
) {
    val w = unit * 1.65f
    val h = unit * 1.25f

    // Cast ground shadow
    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.30f),
        topLeft = Offset(anchor.x - w * 0.56f, anchor.y + h * 0.05f),
        size = Size(w * 1.32f, h * 0.45f)
    )

    // Tall galvanized steel grain silo tucked behind left side of barn
    val siloX = anchor.x - w * 0.50f
    val siloW = w * 0.36f
    val siloH = h * 1.18f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(BuildingSiloMetal, AnimalMilkCream, BuildingSiloShade)),
        topLeft = Offset(siloX, anchor.y - siloH * 0.82f),
        size = Size(siloW, siloH),
        cornerRadius = CornerRadius(siloW * 0.25f, siloW * 0.25f)
    )
    // Domed silver silo cap
    drawOval(
        color = BuildingRoofSlate,
        topLeft = Offset(siloX - 2f, anchor.y - siloH * 0.95f),
        size = Size(siloW + 4f, siloW * 0.65f)
    )

    // Main sunlit barn walls (front + shaded right face)
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(BuildingBarnRed, BuildingBarnRedShade)),
        topLeft = Offset(anchor.x - w * 0.36f, anchor.y - h * 0.52f),
        size = Size(w * 0.88f, h * 0.82f),
        cornerRadius = CornerRadius(6f, 6f)
    )

    // Gambrel roof silhouette
    val roof = Path().apply {
        moveTo(anchor.x - w * 0.46f, anchor.y - h * 0.46f)
        lineTo(anchor.x - w * 0.24f, anchor.y - h * 0.92f)
        lineTo(anchor.x + w * 0.08f, anchor.y - h * 1.08f)
        lineTo(anchor.x + w * 0.40f, anchor.y - h * 0.92f)
        lineTo(anchor.x + w * 0.60f, anchor.y - h * 0.46f)
        close()
    }
    drawPath(roof, BuildingRoofTerracotta)
    drawPath(roof, BuildingStoneLight, style = Stroke(width = 3.2f))

    // Classic white cross-braced barn doors + hayloft window
    val doorLeft = anchor.x - w * 0.14f
    val doorTop = anchor.y - h * 0.16f
    val doorW = w * 0.42f
    val doorH = h * 0.44f
    drawRect(BuildingBarnRedShade, Offset(doorLeft, doorTop), Size(doorW, doorH))
    drawRect(BuildingStoneLight, Offset(doorLeft, doorTop), Size(doorW, doorH), style = Stroke(width = 3f))
    drawLine(BuildingStoneLight, Offset(doorLeft, doorTop), Offset(doorLeft + doorW, doorTop + doorH), 2.5f)
    drawLine(BuildingStoneLight, Offset(doorLeft + doorW, doorTop), Offset(doorLeft, doorTop + doorH), 2.5f)

    // Hayloft window
    drawRoundRect(
        color = BuildingWoodDark,
        topLeft = Offset(anchor.x - w * 0.04f, anchor.y - h * 0.72f),
        size = Size(w * 0.22f, h * 0.22f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = BuildingStoneLight,
        topLeft = Offset(anchor.x - w * 0.04f, anchor.y - h * 0.72f),
        size = Size(w * 0.22f, h * 0.22f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 2.4f)
    )

    drawCountryPin(
        textMeasurer = textMeasurer,
        text = "Barn • $barnItemCount",
        center = Offset(anchor.x + w * 0.05f, anchor.y - h * 1.24f),
        accentColor = CountryHudIvory,
        borderColor = CountryHudWoodBorder,
        textColor = CountryHudInk
    )
}

/** 2. Iconic Country Escape Spinning Windmill Workshop */
internal fun DrawScope.drawSpinningWindmill(
    anchor: Offset,
    unit: Float,
    bladeAngleDeg: Float,
    activeCount: Int,
    readyCount: Int,
    pulse: Float,
    textMeasurer: TextMeasurer
) {
    val towerW = unit * 0.86f
    val towerH = unit * 1.45f

    // Ground shadow
    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.28f),
        topLeft = Offset(anchor.x - towerW * 0.65f, anchor.y + towerH * 0.02f),
        size = Size(towerW * 1.45f, towerH * 0.30f)
    )

    // Tapered whitewashed stone & timber windmill tower
    val tower = Path().apply {
        moveTo(anchor.x - towerW * 0.48f, anchor.y + towerH * 0.16f)
        lineTo(anchor.x - towerW * 0.30f, anchor.y - towerH * 0.78f)
        lineTo(anchor.x + towerW * 0.30f, anchor.y - towerH * 0.78f)
        lineTo(anchor.x + towerW * 0.48f, anchor.y + towerH * 0.16f)
        close()
    }
    drawPath(tower, Brush.horizontalGradient(listOf(BuildingStoneLight, BuildingStoneShade)))
    drawPath(tower, BuildingWoodDark.copy(alpha = 0.45f), style = Stroke(width = 2f))

    // Conical terracotta roof cap
    val cap = Path().apply {
        moveTo(anchor.x - towerW * 0.38f, anchor.y - towerH * 0.74f)
        lineTo(anchor.x, anchor.y - towerH * 1.12f)
        lineTo(anchor.x + towerW * 0.38f, anchor.y - towerH * 0.74f)
        close()
    }
    drawPath(cap, BuildingRoofTerracotta)

    // Arched wooden mill door
    drawRoundRect(
        color = BuildingWoodDark,
        topLeft = Offset(anchor.x - towerW * 0.16f, anchor.y - towerH * 0.20f),
        size = Size(towerW * 0.32f, towerH * 0.36f),
        cornerRadius = CornerRadius(12f, 12f)
    )

    // Rotating 4-sail Country Escape windmill blades
    val hub = Offset(anchor.x, anchor.y - towerH * 0.66f)
    val bladeLen = unit * 1.05f
    rotate(degrees = bladeAngleDeg, pivot = hub) {
        for (i in 0 until 4) {
            rotate(degrees = i * 90f, pivot = hub) {
                // Wooden spar
                drawLine(BuildingWoodDark, hub, hub + Offset(0f, -bladeLen), strokeWidth = 4.2f, cap = StrokeCap.Round)
                // Sunlit canvas sail
                drawRoundRect(
                    color = BuildingSailCream,
                    topLeft = Offset(hub.x + 2.5f, hub.y - bladeLen * 0.94f),
                    size = Size(unit * 0.22f, bladeLen * 0.68f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = BuildingWoodWarm.copy(alpha = 0.65f),
                    topLeft = Offset(hub.x + 2.5f, hub.y - bladeLen * 0.94f),
                    size = Size(unit * 0.22f, bladeLen * 0.68f),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.6f)
                )
            }
        }
    }
    drawCircle(BuildingWoodDark, 7f, hub)
    drawCircle(CountryHudGold, 3.5f, hub)

    val pinText = when {
        readyCount > 0 -> "Windmill • Ready!"
        activeCount > 0 -> "Windmill • Milling"
        else -> "Windmill"
    }
    drawCountryPin(
        textMeasurer = textMeasurer,
        text = pinText,
        center = Offset(anchor.x, anchor.y - towerH * 1.32f - if (readyCount > 0) pulse * 4f else 0f),
        accentColor = if (readyCount > 0) CountryHudGold else CountryHudIvory,
        borderColor = if (readyCount > 0) CountryHudInk else CountryHudWoodBorder,
        textColor = CountryHudInk
    )
}

/** 3. Cozy Country Escape Stone Pastry Oven Workshop */
internal fun DrawScope.drawPastryOven(
    anchor: Offset,
    unit: Float,
    steamPhase: Float,
    activeCount: Int,
    readyCount: Int,
    pulse: Float,
    textMeasurer: TextMeasurer
) {
    val w = unit * 1.38f
    val h = unit * 1.05f

    // Shadow
    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.28f),
        topLeft = Offset(anchor.x - w * 0.56f, anchor.y + h * 0.04f),
        size = Size(w * 1.24f, h * 0.42f)
    )

    // Rising bakery steam puffs from brick chimney
    val chimneyTop = Offset(anchor.x + w * 0.24f, anchor.y - h * 0.98f)
    val puffAlpha = if (activeCount > 0) 0.78f else 0.42f
    for (p in 0..2) {
        val t = (steamPhase + p * 0.33f) % 1f
        val puffPos = chimneyTop + Offset(sin(t * PI.toFloat() * 2f) * 6f, -t * unit * 0.62f)
        drawCircle(
            color = Color.White.copy(alpha = puffAlpha * (1f - t)),
            radius = 5f + t * 8f,
            center = puffPos
        )
    }

    // Brick chimney
    drawRoundRect(
        color = BuildingRoofTerracotta,
        topLeft = Offset(anchor.x + w * 0.14f, anchor.y - h * 1.0f),
        size = Size(w * 0.20f, h * 0.58f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Stone oven cottage body
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(BuildingStoneLight, BuildingStoneShade)),
        topLeft = Offset(anchor.x - w * 0.46f, anchor.y - h * 0.48f),
        size = Size(w * 0.92f, h * 0.72f),
        cornerRadius = CornerRadius(10f, 10f)
    )

    // Terracotta pitched canopy roof
    val roof = Path().apply {
        moveTo(anchor.x - w * 0.56f, anchor.y - h * 0.40f)
        lineTo(anchor.x, anchor.y - h * 0.88f)
        lineTo(anchor.x + w * 0.56f, anchor.y - h * 0.40f)
        close()
    }
    drawPath(roof, BuildingRoofTerracotta)
    drawPath(roof, BuildingWoodDark.copy(alpha = 0.45f), style = Stroke(width = 2.2f))

    // Glowing brick baking hearth arch
    drawOval(
        color = BuildingWoodDark,
        topLeft = Offset(anchor.x - w * 0.22f, anchor.y - h * 0.20f),
        size = Size(w * 0.44f, h * 0.42f)
    )
    drawOval(
        color = BuildingHearthGlow.copy(alpha = if (activeCount > 0) 0.95f else 0.68f),
        topLeft = Offset(anchor.x - w * 0.15f, anchor.y - h * 0.10f),
        size = Size(w * 0.30f, h * 0.26f)
    )

    val pinText = when {
        readyCount > 0 -> "Oven • Ready!"
        activeCount > 0 -> "Oven • Baking"
        else -> "Pastry Oven"
    }
    drawCountryPin(
        textMeasurer = textMeasurer,
        text = pinText,
        center = Offset(anchor.x, anchor.y - h * 1.18f - if (readyCount > 0) pulse * 4f else 0f),
        accentColor = if (readyCount > 0) CountryHudGold else CountryHudIvory,
        borderColor = if (readyCount > 0) CountryHudInk else CountryHudWoodBorder,
        textColor = CountryHudInk
    )
}

/** 4. Country Escape Stone Water Well (Tap to draw +5 Blue Water Droplets!) */
internal fun DrawScope.drawStoneWaterWell(
    anchor: Offset,
    unit: Float,
    wellReady: Boolean,
    cooldownSec: Int,
    pulse: Float,
    textMeasurer: TextMeasurer
) {
    val w = unit * 0.96f
    val h = unit * 0.86f

    // Shadow
    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.28f),
        topLeft = Offset(anchor.x - w * 0.52f, anchor.y + h * 0.04f),
        size = Size(w * 1.18f, h * 0.36f)
    )

    // Circular stone well base
    drawOval(
        brush = Brush.horizontalGradient(listOf(BuildingStoneLight, BuildingStoneShade)),
        topLeft = Offset(anchor.x - w * 0.42f, anchor.y - h * 0.20f),
        size = Size(w * 0.84f, h * 0.48f)
    )
    // Shimmering blue water inside the well
    drawOval(
        color = CountryHudSkyBlue,
        topLeft = Offset(anchor.x - w * 0.30f, anchor.y - h * 0.16f),
        size = Size(w * 0.60f, h * 0.24f)
    )
    // Wooden A-frame roof posts & shingled canopy
    drawLine(BuildingWoodDark, Offset(anchor.x - w * 0.34f, anchor.y - h * 0.05f), Offset(anchor.x - w * 0.34f, anchor.y - h * 0.62f), 5f, StrokeCap.Round)
    drawLine(BuildingWoodDark, Offset(anchor.x + w * 0.34f, anchor.y - h * 0.05f), Offset(anchor.x + w * 0.34f, anchor.y - h * 0.62f), 5f, StrokeCap.Round)
    val canopy = Path().apply {
        moveTo(anchor.x - w * 0.48f, anchor.y - h * 0.56f)
        lineTo(anchor.x, anchor.y - h * 0.96f)
        lineTo(anchor.x + w * 0.48f, anchor.y - h * 0.56f)
        close()
    }
    drawPath(canopy, BuildingRoofSlate)
    drawPath(canopy, BuildingWoodDark, style = Stroke(width = 2f))

    drawCountryPin(
        textMeasurer = textMeasurer,
        text = if (wellReady) "+5 Water" else "Well • ${cooldownSec}s",
        center = Offset(anchor.x, anchor.y - h * 1.18f - if (wellReady) pulse * 4f else 0f),
        accentColor = if (wellReady) CountryHudSkyBlue else CountryHudIvory,
        borderColor = if (wellReady) Color.White else CountryHudWoodBorder,
        textColor = if (wellReady) Color.White else CountryHudInk
    )
}

/** 5. Wooden Farm Order Board with pinned villager requests */
internal fun DrawScope.drawFarmOrderBoard(
    anchor: Offset,
    unit: Float,
    readyOrdersCount: Int,
    pulse: Float,
    textMeasurer: TextMeasurer
) {
    val w = unit * 0.98f
    val h = unit * 0.88f

    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.26f),
        topLeft = Offset(anchor.x - w * 0.48f, anchor.y + h * 0.06f),
        size = Size(w * 1.05f, h * 0.30f)
    )
    // Twin wooden legs
    drawLine(BuildingWoodDark, Offset(anchor.x - w * 0.32f, anchor.y + h * 0.16f), Offset(anchor.x - w * 0.32f, anchor.y - h * 0.56f), 5.5f, StrokeCap.Round)
    drawLine(BuildingWoodDark, Offset(anchor.x + w * 0.32f, anchor.y + h * 0.16f), Offset(anchor.x + w * 0.32f, anchor.y - h * 0.56f), 5.5f, StrokeCap.Round)
    // Framed timber notice board
    drawRoundRect(
        color = BuildingWoodWarm,
        topLeft = Offset(anchor.x - w * 0.44f, anchor.y - h * 0.72f),
        size = Size(w * 0.88f, h * 0.56f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = BuildingWoodDark,
        topLeft = Offset(anchor.x - w * 0.44f, anchor.y - h * 0.72f),
        size = Size(w * 0.88f, h * 0.56f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 3f)
    )
    // 3 little parchment order slips pinned to the board
    listOf(-0.26f, 0f, 0.26f).forEach { ox ->
        drawRoundRect(
            color = CountryHudIvory,
            topLeft = Offset(anchor.x + w * ox - w * 0.09f, anchor.y - h * 0.58f),
            size = Size(w * 0.18f, h * 0.28f),
            cornerRadius = CornerRadius(2.5f, 2.5f)
        )
    }

    drawCountryPin(
        textMeasurer = textMeasurer,
        text = if (readyOrdersCount > 0) "Orders • $readyOrdersCount Ready" else "Order Board",
        center = Offset(anchor.x, anchor.y - h * 0.96f - if (readyOrdersCount > 0) pulse * 4f else 0f),
        accentColor = if (readyOrdersCount > 0) CountryHudEmerald else CountryHudIvory,
        borderColor = if (readyOrdersCount > 0) Color.White else CountryHudWoodBorder,
        textColor = if (readyOrdersCount > 0) Color.White else CountryHudInk
    )
}

/** 6. Roadside Country Farmstand with red-and-cream striped awning */
internal fun DrawScope.drawRoadsideFarmstand(
    anchor: Offset,
    unit: Float,
    textMeasurer: TextMeasurer
) {
    val w = unit * 1.24f
    val h = unit * 0.84f

    drawOval(
        color = WorldShadowOlive.copy(alpha = 0.26f),
        topLeft = Offset(anchor.x - w * 0.52f, anchor.y + h * 0.04f),
        size = Size(w * 1.12f, h * 0.34f)
    )
    // Timber stall counter & posts
    drawRoundRect(
        color = BuildingWoodWarm,
        topLeft = Offset(anchor.x - w * 0.44f, anchor.y - h * 0.22f),
        size = Size(w * 0.88f, h * 0.40f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawLine(BuildingWoodDark, Offset(anchor.x - w * 0.40f, anchor.y - h * 0.20f), Offset(anchor.x - w * 0.40f, anchor.y - h * 0.62f), 4.5f)
    drawLine(BuildingWoodDark, Offset(anchor.x + w * 0.40f, anchor.y - h * 0.20f), Offset(anchor.x + w * 0.40f, anchor.y - h * 0.62f), 4.5f)

    // Striped red & cream market awning
    val stripes = 5
    val sw = (w * 0.96f) / stripes
    for (s in 0 until stripes) {
        drawRoundRect(
            color = if (s % 2 == 0) CountryHudCoral else CountryHudIvory,
            topLeft = Offset(anchor.x - w * 0.48f + s * sw, anchor.y - h * 0.80f),
            size = Size(sw + 1f, h * 0.28f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    drawCountryPin(
        textMeasurer = textMeasurer,
        text = "Farmstand",
        center = Offset(anchor.x, anchor.y - h * 1.04f),
        accentColor = CountryHudIvory,
        borderColor = CountryHudWoodBorder,
        textColor = CountryHudInk
    )
}

/** Crisp sunlit Country Escape floating tag pill */
internal fun DrawScope.drawCountryPin(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    accentColor: Color,
    borderColor: Color,
    textColor: Color
) {
    val measured = textMeasurer.measure(
        text = text,
        style = TextStyle(
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = textColor
        )
    )
    val padH = 12f
    val padV = 5f
    val rectW = measured.size.width + padH * 2f
    val rectH = measured.size.height + padV * 2f
    val topLeft = Offset(center.x - rectW * 0.5f, center.y - rectH * 0.5f)

    // Soft drop shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.18f),
        topLeft = topLeft + Offset(0f, 3f),
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(rectH * 0.5f, rectH * 0.5f)
    )
    drawRoundRect(
        color = accentColor,
        topLeft = topLeft,
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(rectH * 0.5f, rectH * 0.5f)
    )
    drawRoundRect(
        color = borderColor,
        topLeft = topLeft,
        size = Size(rectW, rectH),
        cornerRadius = CornerRadius(rectH * 0.5f, rectH * 0.5f),
        style = Stroke(width = 2f)
    )
    drawText(
        textLayoutResult = measured,
        topLeft = Offset(
            center.x - measured.size.width * 0.5f,
            center.y - measured.size.height * 0.5f
        )
    )
}
