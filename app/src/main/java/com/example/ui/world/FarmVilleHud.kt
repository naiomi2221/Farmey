package com.example.ui.world

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CropType
import com.example.data.FarmAnimal
import com.example.data.FarmPlot
import com.example.data.FarmProgression
import com.example.data.FarmSnapshot
import com.example.ui.components.AnimalArtCanvas
import com.example.ui.components.GoodBadgeIcon
import com.example.ui.theme.CountryHudCoral
import com.example.ui.theme.CountryHudEmerald
import com.example.ui.theme.CountryHudGold
import com.example.ui.theme.CountryHudInk
import com.example.ui.theme.CountryHudIvory
import com.example.ui.theme.CountryHudMuted
import com.example.ui.theme.CountryHudSkyBlue
import com.example.ui.theme.CountryHudSkyDeep
import com.example.ui.theme.CountryHudWoodBorder
import com.example.ui.theme.MeadowMist

@Composable
fun CountryEscapeTopHud(
    snapshot: FarmSnapshot,
    waterDroplets: Int,
    isSignedIn: Boolean,
    onWaterBadgeClick: () -> Unit,
    onCloudSaveClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = snapshot.profile
    val (xpCurrent, xpSpan) = FarmProgression.xpProgressWithinLevel(profile.xp, profile.level.toInt())
    val xpFraction = (xpCurrent.toFloat() / xpSpan.toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Iconic Country Escape Sky-Blue Star Level + Ivory XP Ribbon
        Surface(
            color = CountryHudIvory.copy(alpha = 0.96f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(2.dp, CountryHudWoodBorder),
            shadowElevation = 6.dp,
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Surface(
                    color = CountryHudSkyBlue,
                    shape = CircleShape,
                    border = BorderStroke(2.dp, Color.White),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = CountryHudGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${profile.level}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.widthIn(min = 76.dp, max = 136.dp)
                ) {
                    Text(
                        text = profile.farmName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = CountryHudInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { xpFraction },
                        color = CountryHudSkyBlue,
                        trackColor = CountryHudWoodBorder.copy(alpha = 0.20f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right: Gold Coins + Blue Water Droplets + Optional Cloud Save / Settings
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Coins pill
            Surface(
                color = CountryHudIvory.copy(alpha = 0.96f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(2.dp, CountryHudWoodBorder),
                shadowElevation = 5.dp,
                modifier = Modifier.testTag("coins_balance_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = stringResource(R.string.cd_coins_icon),
                        tint = CountryHudGold,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${profile.coins}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CountryHudInk
                    )
                }
            }

            // Blue Water Droplet pill
            Surface(
                color = CountryHudIvory.copy(alpha = 0.96f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(2.dp, CountryHudSkyBlue),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onWaterBadgeClick)
                    .testTag("water_droplets_badge")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = stringResource(R.string.cd_water_icon),
                        tint = CountryHudSkyBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$waterDroplets/${FarmProgression.MAX_WATER}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CountryHudSkyDeep
                    )
                }
            }

            // Settings circular medallion
            Surface(
                color = CountryHudIvory.copy(alpha = 0.96f),
                shape = CircleShape,
                border = BorderStroke(2.dp, if (isSignedIn) CountryHudEmerald else CountryHudWoodBorder),
                shadowElevation = 5.dp
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("farm_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_farm_settings),
                        tint = CountryHudInk
                    )
                }
            }
        }
    }
}

/**
 * Open-world corner medallions in the style of FarmVille 2: Country Escape —
 * keeps the sunny coastal farm wide open while placing Barn, Orders, Water, Harvest & Shop at your thumbs.
 */
@Composable
fun CountryEscapeCornerControls(
    barnItemCount: Long,
    thirstyCount: Int,
    readyCount: Int,
    readyOrdersCount: Int,
    seedTrayOpen: Boolean,
    onRecenter: () -> Unit,
    onOpenBarn: () -> Unit,
    onOpenOrders: () -> Unit,
    onWaterAll: () -> Unit,
    onHarvestAll: () -> Unit,
    onToggleSeeds: () -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        // Bottom-left cluster: Recenter + Orders + Barn
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            CountryMedallionButton(
                icon = Icons.Rounded.Inventory2,
                label = "Barn",
                containerColor = CountryHudIvory,
                iconTint = CountryHudCoral,
                borderColor = CountryHudWoodBorder,
                badgeCount = barnItemCount.toInt().coerceAtMost(99),
                badgeColor = CountryHudWoodBorder,
                onClick = onOpenBarn,
                testTagName = "dock_barn_button"
            )
            CountryMedallionButton(
                icon = Icons.Rounded.ListAlt,
                label = "Orders",
                containerColor = CountryHudIvory,
                iconTint = CountryHudEmerald,
                borderColor = CountryHudWoodBorder,
                badgeCount = readyOrdersCount,
                badgeColor = CountryHudEmerald,
                onClick = onOpenOrders,
                testTagName = "dock_orders_button"
            )
            Surface(
                color = CountryHudIvory.copy(alpha = 0.94f),
                shape = CircleShape,
                border = BorderStroke(2.dp, CountryHudWoodBorder),
                shadowElevation = 4.dp
            ) {
                IconButton(
                    onClick = onRecenter,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("recenter_camera_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = stringResource(R.string.cd_recenter_camera),
                        tint = CountryHudInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom-right cluster: Water + Seeds + Harvest + Shop
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            CountryMedallionButton(
                icon = Icons.Rounded.WaterDrop,
                label = "Water",
                containerColor = if (thirstyCount > 0) CountryHudSkyBlue else CountryHudIvory,
                iconTint = if (thirstyCount > 0) Color.White else CountryHudSkyBlue,
                borderColor = if (thirstyCount > 0) Color.White else CountryHudSkyBlue,
                badgeCount = thirstyCount,
                badgeColor = CountryHudSkyDeep,
                onClick = onWaterAll,
                testTagName = "dock_water_button"
            )
            CountryMedallionButton(
                icon = Icons.Rounded.Eco,
                label = "Seeds",
                containerColor = if (seedTrayOpen) CountryHudEmerald else CountryHudIvory,
                iconTint = if (seedTrayOpen) Color.White else CountryHudEmerald,
                borderColor = if (seedTrayOpen) Color.White else CountryHudWoodBorder,
                badgeCount = 0,
                badgeColor = CountryHudEmerald,
                onClick = onToggleSeeds,
                testTagName = "dock_seeds_button"
            )
            CountryMedallionButton(
                icon = Icons.Rounded.AutoAwesome,
                label = "Collect",
                containerColor = if (readyCount > 0) CountryHudGold else CountryHudIvory,
                iconTint = if (readyCount > 0) CountryHudInk else CountryHudGold,
                borderColor = if (readyCount > 0) Color.White else CountryHudWoodBorder,
                badgeCount = readyCount,
                badgeColor = CountryHudCoral,
                onClick = onHarvestAll,
                testTagName = "dock_harvest_button"
            )
            CountryMedallionButton(
                icon = Icons.Rounded.Storefront,
                label = "Market",
                containerColor = CountryHudCoral,
                iconTint = Color.White,
                borderColor = Color.White,
                badgeCount = 0,
                badgeColor = CountryHudGold,
                onClick = onOpenShop,
                testTagName = "dock_market_button"
            )
        }
    }
}

@Composable
private fun CountryMedallionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    iconTint: Color,
    borderColor: Color,
    badgeCount: Int,
    badgeColor: Color,
    onClick: () -> Unit,
    testTagName: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = badgeColor,
                        contentColor = Color.White
                    ) {
                        Text(text = "$badgeCount")
                    }
                }
            }
        ) {
            Surface(
                color = containerColor,
                shape = CircleShape,
                border = BorderStroke(2.5.dp, borderColor),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClick)
                    .testTag(testTagName)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
        Surface(
            color = CountryHudIvory.copy(alpha = 0.92f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, CountryHudWoodBorder.copy(alpha = 0.55f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = CountryHudInk,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * Iconic Country Escape Contextual Seed Ribbon — opens when tapping an empty soil plot or the Seeds medallion.
 * Tapping a seed plants it directly into the selected plot, or "Plant All" fills every open bed!
 */
@Composable
fun CountrySeedTrayOverlay(
    visible: Boolean,
    targetPlot: FarmPlot?,
    selectedSeed: CropType,
    level: Int,
    coins: Long,
    emptyPlotCount: Int,
    onPickSeed: (CropType) -> Unit,
    onPlantAllEmpty: (CropType) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            color = CountryHudIvory.copy(alpha = 0.98f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.5.dp, CountryHudWoodBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .padding(horizontal = 12.dp)
                .testTag("country_seed_tray")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (targetPlot != null) {
                            "Plant Plot #${targetPlot.plotIndex + 1} — tap a seed"
                        } else {
                            "Seed Pouch • Tap empty plots to plant"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = CountryHudInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (emptyPlotCount > 1) {
                        FilledTonalButton(
                            onClick = { onPlantAllEmpty(selectedSeed) },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CountryHudEmerald,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("plant_all_empty_button")
                        ) {
                            Text(
                                text = "Plant All ($emptyPlotCount)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close seed pouch", tint = CountryHudInk)
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(CropType.plantable, key = { it.name }) { crop ->
                        val isSelected = crop == selectedSeed
                        val unlocked = level >= crop.unlockLevel
                        val affordable = coins >= crop.seedCost

                        Surface(
                            color = if (isSelected) MeadowMist else Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.5.dp else 1.2.dp,
                                color = if (isSelected) CountryHudEmerald else CountryHudWoodBorder.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .width(102.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onPickSeed(crop) }
                                .testTag("seed_chip_${crop.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            ) {
                                crop.good?.let { GoodBadgeIcon(good = it, size = 36.dp) }
                                Text(
                                    text = crop.displayName.substringAfterLast(" "),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CountryHudInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (!unlocked) "Lv.${crop.unlockLevel}" else "${crop.seedCost}c • ${crop.growthSeconds}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        !unlocked -> CountryHudMuted
                                        affordable -> CountryHudEmerald
                                        else -> CountryHudCoral
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Contextual Floating Plot Popover when tapping a growing plot — shows timer & 1-tap Water Droplet boost!
 */
@Composable
fun CountryGrowingPlotPopover(
    plot: FarmPlot,
    nowMs: Long,
    waterDroplets: Int,
    onWaterPlot: () -> Unit,
    onDrawWell: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = plot.growthProgress(nowMs)
    val remaining = plot.remainingSeconds(nowMs)

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.5.dp, CountryHudWoodBorder),
        colors = CardDefaults.cardColors(containerColor = CountryHudIvory),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = 16.dp)
            .testTag("growing_plot_popover")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                plot.crop.good?.let { GoodBadgeIcon(good = it, size = 46.dp) }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = plot.crop.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CountryHudInk
                    )
                    Text(
                        text = if (plot.watered) "Watered (2× speed) • Ready in ${remaining}s" else "Growing • Ready in ${remaining}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (plot.watered) CountryHudSkyDeep else CountryHudMuted
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (plot.watered) CountryHudSkyBlue else CountryHudEmerald,
                        trackColor = CountryHudWoodBorder.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = CountryHudInk)
                }
            }

            if (!plot.watered) {
                if (waterDroplets > 0) {
                    Button(
                        onClick = onWaterPlot,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CountryHudSkyBlue,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Splash Water (-1 💧) for 2× Growth")
                    }
                } else {
                    OutlinedButton(
                        onClick = onDrawWell,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, CountryHudSkyBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CountryHudSkyDeep),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Out of Water — Draw from Stone Well")
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingAnimalCareCard(
    animal: FarmAnimal,
    nowMs: Long,
    wheatInBarn: Long,
    onCollect: () -> Unit,
    onFeed: () -> Unit,
    onPet: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val species = animal.animalSpecies
    val isReady = animal.isReady(nowMs)
    val remaining = animal.remainingSeconds(nowMs)

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.5.dp, CountryHudWoodBorder),
        colors = CardDefaults.cardColors(containerColor = CountryHudIvory),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .padding(horizontal = 16.dp)
            .testTag("animal_care_popover")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MeadowMist,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, CountryHudWoodBorder.copy(alpha = 0.45f)),
                    modifier = Modifier.size(64.dp)
                ) {
                    AnimalArtCanvas(
                        species = species,
                        isReady = isReady,
                        modifier = Modifier.padding(4.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${animal.nickname} • ${species.displayName}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = CountryHudInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = stringResource(R.string.cd_heart_icon),
                            tint = CountryHudCoral,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${animal.happiness}% happy • ${if (isReady) "Ready to collect!" else "${remaining}s left"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CountryHudMuted
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = CountryHudInk
                    )
                }
            }

            if (isReady) {
                Button(
                    onClick = onCollect,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CountryHudGold,
                        contentColor = CountryHudInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.animal_collect, species.good.displayName))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onFeed,
                        enabled = wheatInBarn >= 1L,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CountryHudEmerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Grass, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "${stringResource(R.string.animal_feed)} ($wheatInBarn)")
                    }
                    OutlinedButton(
                        onClick = onPet,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, CountryHudWoodBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CountryHudInk),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Pets, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.animal_pet))
                    }
                }
            }
        }
    }
}
