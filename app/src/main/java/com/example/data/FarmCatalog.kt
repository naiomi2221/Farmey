package com.example.data

import kotlin.random.Random

enum class CropType(
    val displayName: String,
    val seedCost: Int,
    val growthSeconds: Int,
    val harvestYield: Int,
    val xpReward: Int,
    val unlockLevel: Int,
    val good: FarmGood?
) {
    NONE("Empty", 0, 0, 0, 0, 1, null),
    WHEAT("Golden Wheat", 4, 10, 2, 8, 1, FarmGood.WHEAT),
    CARROT("Sweet Carrots", 10, 20, 2, 14, 1, FarmGood.CARROT),
    STRAWBERRY("Ruby Berries", 22, 35, 2, 24, 1, FarmGood.STRAWBERRY),
    CORN("Honey Corn", 36, 50, 2, 35, 2, FarmGood.CORN),
    SUNFLOWER("Sunflowers", 55, 70, 2, 50, 3, FarmGood.SUNFLOWER),
    PUMPKIN("Harvest Pumpkin", 80, 95, 2, 72, 4, FarmGood.PUMPKIN);

    val growthDurationMs: Long get() = growthSeconds * 1000L

    companion object {
        val plantable: List<CropType> = entries.filter { it != NONE }

        fun fromRaw(raw: String): CropType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AnimalSpecies(
    val displayName: String,
    val defaultNickname: String,
    val adoptCost: Int,
    val productionSeconds: Int,
    val xpReward: Int,
    val unlockLevel: Int,
    val good: FarmGood
) {
    HEN("Meadow Hen", "Clover", 50, 25, 14, 1, FarmGood.EGG),
    COW("Buttercup Cow", "Daisy", 140, 45, 28, 1, FarmGood.MILK),
    SHEEP("Woolly Sheep", "Bramble", 240, 60, 40, 2, FarmGood.WOOL),
    BEES("Sunbeam Hive", "Buzz", 360, 75, 55, 3, FarmGood.HONEY),
    PIG("Truffle Pig", "Pippin", 520, 90, 75, 4, FarmGood.TRUFFLE);

    val productionDurationMs: Long get() = productionSeconds * 1000L

    companion object {
        fun fromRaw(raw: String): AnimalSpecies =
            entries.firstOrNull { it.name == raw } ?: HEN
    }
}

enum class GoodCategory { CROP, ANIMAL }

enum class FarmGood(
    val displayName: String,
    val sellPrice: Int,
    val category: GoodCategory
) {
    WHEAT("Wheat", 6, GoodCategory.CROP),
    CARROT("Carrot", 13, GoodCategory.CROP),
    STRAWBERRY("Strawberry", 26, GoodCategory.CROP),
    CORN("Sweet Corn", 42, GoodCategory.CROP),
    SUNFLOWER("Sunflower", 65, GoodCategory.CROP),
    PUMPKIN("Pumpkin", 96, GoodCategory.CROP),
    EGG("Fresh Egg", 22, GoodCategory.ANIMAL),
    MILK("Creamy Milk", 44, GoodCategory.ANIMAL),
    WOOL("Soft Wool", 68, GoodCategory.ANIMAL),
    HONEY("Golden Honey", 95, GoodCategory.ANIMAL),
    TRUFFLE("Wild Truffle", 135, GoodCategory.ANIMAL);

    companion object {
        fun fromRaw(raw: String): FarmGood =
            entries.firstOrNull { it.name == raw } ?: WHEAT
    }
}

enum class WorkshopType(val displayName: String, val subtitle: String) {
    WINDMILL("Coastal Windmill", "Mill fresh grain & churn country staples"),
    PASTRY_OVEN("Pastry Oven", "Bake rustic pies, breads & farmhouse treats")
}

enum class CraftRecipe(
    val workshop: WorkshopType,
    val displayName: String,
    val ingredients: Map<FarmGood, Long>,
    val craftSeconds: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val unlockLevel: Int
) {
    COUNTRY_FLOUR(
        workshop = WorkshopType.WINDMILL,
        displayName = "Stoneground Flour",
        ingredients = mapOf(FarmGood.WHEAT to 2L),
        craftSeconds = 12,
        rewardCoins = 26,
        rewardXp = 18,
        unlockLevel = 1
    ),
    SWEET_CORNMEAL(
        workshop = WorkshopType.WINDMILL,
        displayName = "Golden Cornmeal",
        ingredients = mapOf(FarmGood.CORN to 1L, FarmGood.WHEAT to 1L),
        craftSeconds = 18,
        rewardCoins = 74,
        rewardXp = 34,
        unlockLevel = 2
    ),
    FARMHOUSE_BUTTER(
        workshop = WorkshopType.WINDMILL,
        displayName = "Churned Butter",
        ingredients = mapOf(FarmGood.MILK to 1L),
        craftSeconds = 16,
        rewardCoins = 68,
        rewardXp = 30,
        unlockLevel = 1
    ),
    COUNTRY_BREAD(
        workshop = WorkshopType.PASTRY_OVEN,
        displayName = "Country Biscuit Loaf",
        ingredients = mapOf(FarmGood.WHEAT to 2L, FarmGood.EGG to 1L),
        craftSeconds = 15,
        rewardCoins = 58,
        rewardXp = 32,
        unlockLevel = 1
    ),
    BERRY_TART(
        workshop = WorkshopType.PASTRY_OVEN,
        displayName = "Coastal Berry Tart",
        ingredients = mapOf(FarmGood.STRAWBERRY to 1L, FarmGood.WHEAT to 1L),
        craftSeconds = 20,
        rewardCoins = 56,
        rewardXp = 30,
        unlockLevel = 1
    ),
    CARROT_CAKE(
        workshop = WorkshopType.PASTRY_OVEN,
        displayName = "Spiced Carrot Cake",
        ingredients = mapOf(FarmGood.CARROT to 2L, FarmGood.EGG to 1L),
        craftSeconds = 22,
        rewardCoins = 82,
        rewardXp = 42,
        unlockLevel = 1
    ),
    HARVEST_PIE(
        workshop = WorkshopType.PASTRY_OVEN,
        displayName = "Autumn Pumpkin Pie",
        ingredients = mapOf(FarmGood.PUMPKIN to 1L, FarmGood.WHEAT to 1L, FarmGood.EGG to 1L),
        craftSeconds = 28,
        rewardCoins = 185,
        rewardXp = 75,
        unlockLevel = 3
    );

    val craftDurationMs: Long get() = craftSeconds * 1000L

    companion object {
        fun forWorkshop(workshop: WorkshopType): List<CraftRecipe> =
            entries.filter { it.workshop == workshop }
    }
}

data class ActiveCraft(
    val id: String,
    val recipe: CraftRecipe,
    val startedAtMs: Long
) {
    fun progress(nowMs: Long): Float {
        val elapsed = (nowMs - startedAtMs).coerceAtLeast(0L)
        return (elapsed.toFloat() / recipe.craftDurationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun isReady(nowMs: Long): Boolean = (nowMs - startedAtMs) >= recipe.craftDurationMs

    fun remainingSeconds(nowMs: Long): Int {
        val rem = (recipe.craftDurationMs - (nowMs - startedAtMs)).coerceAtLeast(0L)
        return ((rem + 999L) / 1000L).toInt()
    }
}

object FarmProgression {
    const val TOTAL_PLOTS = 9
    const val STARTING_PLOTS = 4
    const val STARTING_COINS = 120L
    const val MAX_WATER = 15
    const val WELL_REFILL_AMOUNT = 5
    const val WELL_COOLDOWN_MS = 20_000L
    const val WATER_REGEN_MS = 12_000L

    private val plotCosts = mapOf(
        4 to 60L,
        5 to 110L,
        6 to 180L,
        7 to 260L,
        8 to 360L
    )

    fun costToUnlockPlot(currentUnlocked: Int): Long =
        plotCosts[currentUnlocked] ?: 400L

    fun xpThresholdForLevel(level: Int): Long {
        val clamped = level.coerceAtLeast(1)
        return ((clamped - 1) * (clamped - 1) * 35L) + ((clamped - 1) * 65L)
    }

    fun computeLevel(xp: Long): Int {
        var lvl = 1
        while (lvl < 100 && xp >= xpThresholdForLevel(lvl + 1)) {
            lvl++
        }
        return lvl
    }

    fun xpProgressWithinLevel(xp: Long, level: Int): Pair<Long, Long> {
        val start = xpThresholdForLevel(level)
        val end = xpThresholdForLevel(level + 1)
        val current = (xp - start).coerceAtLeast(0L)
        val span = (end - start).coerceAtLeast(1L)
        return current to span
    }

    data class GeneratedOrder(
        val customerName: String,
        val title: String,
        val itemKey: String,
        val requiredQty: Int,
        val rewardCoins: Int,
        val rewardXp: Int
    )

    private val villagers = listOf(
        "Marie's Kitchen" to "Coastal Bakery",
        "Eagle Eye Eddie" to "Harbor Delivery",
        "Chef Mateo" to "Country Kitchen",
        "Florist Jun" to "Meadow Bouquet",
        "Innkeeper Nora" to "Cove Inn Pantry",
        "Grocer Priya" to "Village Farmstand"
    )

    fun generateOrder(
        level: Int,
        ownedSpecies: Set<AnimalSpecies>,
        seed: Int = Random.nextInt()
    ): GeneratedOrder {
        val rng = Random(seed)
        val availableGoods = buildList {
            CropType.plantable
                .filter { it.unlockLevel <= level }
                .mapNotNull { it.good }
                .forEach { add(it) }
            ownedSpecies.forEach { add(it.good) }
        }.ifEmpty { listOf(FarmGood.WHEAT, FarmGood.CARROT, FarmGood.EGG) }

        val good = availableGoods[rng.nextInt(availableGoods.size)]
        val qty = when (good.category) {
            GoodCategory.CROP -> rng.nextInt(2, 5)
            GoodCategory.ANIMAL -> rng.nextInt(1, 3)
        }
        val (customer, shop) = villagers[rng.nextInt(villagers.size)]
        val baseValue = good.sellPrice * qty
        val bonusCoins = (baseValue * 1.45).toInt().coerceAtLeast(baseValue + 10)
        val xp = (18 + qty * 8 + level * 4).coerceAtMost(500)

        return GeneratedOrder(
            customerName = customer,
            title = "$shop: ${good.displayName}",
            itemKey = good.name,
            requiredQty = qty,
            rewardCoins = bonusCoins,
            rewardXp = xp
        )
    }
}
