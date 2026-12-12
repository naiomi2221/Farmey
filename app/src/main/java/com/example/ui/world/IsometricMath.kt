package com.example.ui.world

import androidx.compose.ui.geometry.Offset
import com.example.data.WorkshopType
import kotlin.math.abs

/**
 * Spatial coordinate & hit-testing layout for the sunlit coastal Country Escape farm valley.
 * Every structure, pasture grazing spot, coastal cove, and 3x3 raised soil grid is anchored
 * proportionally around the canvas center so pan/zoom works seamlessly across all screen sizes.
 */
data class CountryEscapeLayout(
    val width: Float,
    val height: Float,
    val tileHalfW: Float,
    val tileHalfH: Float,
    val fieldOrigin: Offset
) {
    /** Isometric center of plot (col, row) in the 3x3 sunlit field grid. */
    fun plotCenter(col: Int, row: Int): Offset {
        val x = fieldOrigin.x + (col - row) * tileHalfW
        val y = fieldOrigin.y + (col + row) * tileHalfH
        return Offset(x, y)
    }

    /** Four diamond corners [top, right, bottom, left] of plot (col, row), inset slightly for timber paths. */
    fun plotQuad(col: Int, row: Int, scale: Float = 0.88f): List<Offset> {
        val c = plotCenter(col, row)
        val hw = tileHalfW * scale
        val hh = tileHalfH * scale
        return listOf(
            Offset(c.x, c.y - hh),
            Offset(c.x + hw, c.y),
            Offset(c.x, c.y + hh),
            Offset(c.x - hw, c.y)
        )
    }

    /** Exact isometric diamond hit-test for the 3x3 field plots. */
    fun hitTestPlot(worldPt: Offset): Int? {
        for (row in 0 until 3) {
            for (col in 0 until 3) {
                val c = plotCenter(col, row)
                val dx = abs(worldPt.x - c.x) / (tileHalfW * 0.94f)
                val dy = abs(worldPt.y - c.y) / (tileHalfH * 0.94f)
                if (dx + dy <= 1f) {
                    return row * 3 + col
                }
            }
        }
        return null
    }

    // Iconic Country Escape Homestead Station Anchors
    val barnAnchor: Offset get() = Offset(fieldOrigin.x - tileHalfW * 2.55f, fieldOrigin.y - tileHalfH * 2.05f)
    val windmillAnchor: Offset get() = Offset(fieldOrigin.x - tileHalfW * 0.15f, fieldOrigin.y - tileHalfH * 3.15f)
    val pastryOvenAnchor: Offset get() = Offset(fieldOrigin.x + tileHalfW * 2.35f, fieldOrigin.y - tileHalfH * 1.95f)
    val waterWellAnchor: Offset get() = Offset(fieldOrigin.x - tileHalfW * 2.75f, fieldOrigin.y + tileHalfH * 1.15f)
    val orderBoardAnchor: Offset get() = Offset(fieldOrigin.x + tileHalfW * 2.85f, fieldOrigin.y + tileHalfH * 0.85f)
    val farmstandAnchor: Offset get() = Offset(fieldOrigin.x - tileHalfW * 1.75f, fieldOrigin.y + tileHalfH * 4.35f)
    val pierAnchor: Offset get() = Offset(fieldOrigin.x + tileHalfW * 2.30f, fieldOrigin.y + tileHalfH * 4.45f)

    // Pasture corral center (tucked right beside the Red Barn & Windmill)
    val pastureCenter: Offset get() = Offset(fieldOrigin.x - tileHalfW * 0.55f, fieldOrigin.y - tileHalfH * 1.30f)

    fun animalSpot(index: Int): Offset {
        val offsets = listOf(
            Offset(-tileHalfW * 0.85f, -tileHalfH * 0.15f),
            Offset(tileHalfW * 0.35f, -tileHalfH * 0.30f),
            Offset(-tileHalfW * 0.25f, tileHalfH * 0.28f),
            Offset(tileHalfW * 0.95f, tileHalfH * 0.15f),
            Offset(-tileHalfW * 1.25f, tileHalfH * 0.20f),
            Offset(tileHalfW * 0.65f, -tileHalfH * 0.65f)
        )
        return pastureCenter + offsets[index % offsets.size]
    }

    fun burstAnchor(anchorKey: String): Offset = when {
        anchorKey.startsWith("plot_") -> {
            val idx = anchorKey.removePrefix("plot_").toIntOrNull()?.coerceIn(0, 8) ?: 0
            plotCenter(idx % 3, idx / 3) - Offset(0f, tileHalfH * 0.7f)
        }
        anchorKey.startsWith("animal_") -> {
            val idx = anchorKey.removePrefix("animal_").toIntOrNull() ?: 0
            animalSpot(idx) - Offset(0f, tileHalfH * 0.8f)
        }
        anchorKey == "well" -> waterWellAnchor - Offset(0f, tileHalfH * 1.0f)
        anchorKey == "windmill" -> windmillAnchor - Offset(0f, tileHalfH * 1.5f)
        anchorKey == "oven" -> pastryOvenAnchor - Offset(0f, tileHalfH * 1.2f)
        anchorKey == "orders" -> orderBoardAnchor - Offset(0f, tileHalfH * 1.0f)
        else -> fieldOrigin
    }

    val buildingHitRadius: Float get() = tileHalfW * 1.15f
    val smallStationHitRadius: Float get() = tileHalfW * 0.95f
    val animalHitRadius: Float get() = tileHalfW * 0.52f

    companion object {
        fun forCanvas(canvasWidth: Float, canvasHeight: Float): CountryEscapeLayout {
            val baseUnit = minOf(canvasWidth / 6.2f, canvasHeight / 10.2f).coerceIn(48f, 92f)
            val tileHalfW = baseUnit * 0.98f
            val tileHalfH = tileHalfW * 0.54f
            val origin = Offset(canvasWidth * 0.50f, canvasHeight * 0.45f)
            return CountryEscapeLayout(
                width = canvasWidth,
                height = canvasHeight,
                tileHalfW = tileHalfW,
                tileHalfH = tileHalfH,
                fieldOrigin = origin
            )
        }
    }
}

sealed interface WorldTapTarget {
    data class Plot(val plotIndex: Int) : WorldTapTarget
    data class Animal(val animalId: String, val animalIndex: Int) : WorldTapTarget
    data object Barn : WorldTapTarget
    data object MarketStand : WorldTapTarget
    data object OrderBoard : WorldTapTarget
    data object WaterWell : WorldTapTarget
    data class Workshop(val type: WorkshopType) : WorldTapTarget
    data object EmptyGround : WorldTapTarget
}
