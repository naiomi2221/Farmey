package com.example.ui.world

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WindPower
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActiveCraft
import com.example.data.CraftRecipe
import com.example.data.FarmSnapshot
import com.example.data.WorkshopType
import com.example.ui.components.GoodBadgeIcon
import com.example.ui.theme.CountryHudCoral
import com.example.ui.theme.CountryHudEmerald
import com.example.ui.theme.CountryHudGold
import com.example.ui.theme.CountryHudInk
import com.example.ui.theme.CountryHudIvory
import com.example.ui.theme.CountryHudMuted
import com.example.ui.theme.CountryHudSkyBlue
import com.example.ui.theme.CountryHudWoodBorder
import com.example.ui.theme.MeadowMist

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryWorkshopSheet(
    workshop: WorkshopType,
    snapshot: FarmSnapshot,
    activeCrafts: List<ActiveCraft>,
    nowMs: Long,
    onStartCraft: (CraftRecipe) -> Unit,
    onCollectCraft: (ActiveCraft) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recipes = CraftRecipe.forWorkshop(workshop)
    val queue = activeCrafts.filter { it.recipe.workshop == workshop }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CountryHudIvory,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 16.dp)
                .testTag("workshop_sheet_${workshop.name.lowercase()}"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Workshop Title Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = if (workshop == WorkshopType.WINDMILL) CountryHudSkyBlue else CountryHudCoral,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(50.dp)
                ) {
                    Icon(
                        imageVector = if (workshop == WorkshopType.WINDMILL) Icons.Rounded.WindPower else Icons.Rounded.BakeryDining,
                        contentDescription = workshop.displayName,
                        tint = Color.White,
                        modifier = Modifier.padding(11.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = workshop.displayName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = CountryHudInk
                    )
                    Text(
                        text = workshop.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CountryHudMuted
                    )
                }
            }

            // Active Crafting Slots (3 slots, just like FarmVille 2: Country Escape)
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, CountryHudWoodBorder.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Crafting Queue (${queue.size}/3)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = CountryHudInk
                    )
                    if (queue.isEmpty()) {
                        Text(
                            text = "Pick a country recipe below to start milling or baking for bonus coins & XP!",
                            style = MaterialTheme.typography.bodySmall,
                            color = CountryHudMuted
                        )
                    } else {
                        queue.forEach { craft ->
                            val ready = craft.isReady(nowMs)
                            val progress = craft.progress(nowMs)
                            val rem = craft.remainingSeconds(nowMs)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = craft.recipe.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CountryHudInk
                                    )
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = if (ready) CountryHudGold else CountryHudEmerald,
                                        trackColor = CountryHudWoodBorder.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }
                                if (ready) {
                                    Button(
                                        onClick = { onCollectCraft(craft) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CountryHudGold,
                                            contentColor = CountryHudInk
                                        ),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("+${craft.recipe.rewardCoins}c")
                                    }
                                } else {
                                    Surface(
                                        color = MeadowMist,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "${rem}s",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = CountryHudEmerald,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Artisanal Recipe Catalog
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(recipes, key = { it.name }) { recipe ->
                    val unlocked = snapshot.profile.level >= recipe.unlockLevel
                    val hasIngredients = recipe.ingredients.all { (good, need) ->
                        (snapshot.inventory[good] ?: 0L) >= need
                    }
                    val canCraft = unlocked && hasIngredients && queue.size < 3

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = if (canCraft) 2.dp else 1.dp,
                            color = if (canCraft) CountryHudEmerald else CountryHudWoodBorder.copy(alpha = 0.4f)
                        ),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = recipe.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = CountryHudInk
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.MonetizationOn, null, tint = CountryHudGold, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("+${recipe.rewardCoins}", style = MaterialTheme.typography.labelMedium, color = CountryHudInk)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Star, null, tint = CountryHudSkyBlue, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("+${recipe.rewardXp} XP • ${recipe.craftSeconds}s", style = MaterialTheme.typography.labelMedium, color = CountryHudMuted)
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onStartCraft(recipe) },
                                    enabled = canCraft,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CountryHudEmerald,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("craft_button_${recipe.name.lowercase()}")
                                ) {
                                    Text(if (!unlocked) "Lv.${recipe.unlockLevel}" else "Craft")
                                }
                            }

                            // Ingredient chips showing Barn stock
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                recipe.ingredients.forEach { (good, need) ->
                                    val have = snapshot.inventory[good] ?: 0L
                                    val enough = have >= need
                                    Surface(
                                        color = if (enough) MeadowMist else CountryHudCoral.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            GoodBadgeIcon(good = good, size = 20.dp)
                                            Text(
                                                text = "$have/$need ${good.displayName}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (enough) CountryHudEmerald else CountryHudCoral
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
