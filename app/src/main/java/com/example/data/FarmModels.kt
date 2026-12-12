package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class FarmProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val farmName: String = "Sunmeadow Farm",
    val coins: Long = FarmProgression.STARTING_COINS,
    val xp: Long = 0L,
    val level: Long = 1L,
    val totalHarvests: Long = 0L,
    val totalOrdersCompleted: Long = 0L,
    val unlockedPlots: Long = FarmProgression.STARTING_PLOTS.toLong(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FarmPlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plotIndex: Long = 0L,
    val cropType: String = CropType.NONE.name,
    val plantedAtMs: Long = 0L,
    val growthDurationMs: Long = 0L,
    val watered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val crop: CropType get() = CropType.fromRaw(cropType)

    fun growthProgress(nowMs: Long): Float {
        if (crop == CropType.NONE || growthDurationMs <= 0L) return 0f
        val elapsed = (nowMs - plantedAtMs).coerceAtLeast(0L)
        return (elapsed.toFloat() / growthDurationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun remainingSeconds(nowMs: Long): Int {
        if (crop == CropType.NONE || growthDurationMs <= 0L) return 0
        val remainingMs = (plantedAtMs + growthDurationMs - nowMs).coerceAtLeast(0L)
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    fun isReady(nowMs: Long): Boolean =
        crop != CropType.NONE && growthDurationMs > 0L && nowMs >= plantedAtMs + growthDurationMs
}

@Keep
@IgnoreExtraProperties
data class FarmAnimal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val species: String = AnimalSpecies.HEN.name,
    val nickname: String = "Clover",
    val happiness: Long = 80L,
    val lastCollectedAtMs: Long = 0L,
    val productionDurationMs: Long = AnimalSpecies.HEN.productionDurationMs,
    val fed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val animalSpecies: AnimalSpecies get() = AnimalSpecies.fromRaw(species)

    fun productionProgress(nowMs: Long): Float {
        if (productionDurationMs <= 0L) return 1f
        val elapsed = (nowMs - lastCollectedAtMs).coerceAtLeast(0L)
        return (elapsed.toFloat() / productionDurationMs.toFloat()).coerceIn(0f, 1f)
    }

    fun remainingSeconds(nowMs: Long): Int {
        val remainingMs = (lastCollectedAtMs + productionDurationMs - nowMs).coerceAtLeast(0L)
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    fun isReady(nowMs: Long): Boolean =
        nowMs >= lastCollectedAtMs + productionDurationMs
}

@Keep
@IgnoreExtraProperties
data class BarnItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemKey: String = FarmGood.WHEAT.name,
    val quantity: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val good: FarmGood get() = FarmGood.fromRaw(itemKey)
}

@Keep
@IgnoreExtraProperties
data class MarketOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotIndex: Long = 0L,
    val customerName: String = "",
    val title: String = "",
    val itemKey: String = FarmGood.WHEAT.name,
    val requiredQty: Long = 1L,
    val rewardCoins: Long = 20L,
    val rewardXp: Long = 15L,
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val good: FarmGood get() = FarmGood.fromRaw(itemKey)
}

data class FarmSnapshot(
    val profile: FarmProfile,
    val plots: List<FarmPlot>,
    val animals: List<FarmAnimal>,
    val inventory: Map<FarmGood, Long>,
    val orders: List<MarketOrder>
)
