package com.example.ui.farm

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveCraft
import com.example.data.AnimalSpecies
import com.example.data.CraftRecipe
import com.example.data.CropType
import com.example.data.FarmAnimal
import com.example.data.FarmGood
import com.example.data.FarmPlot
import com.example.data.FarmProfile
import com.example.data.FarmProgression
import com.example.data.FarmRepository
import com.example.data.FarmSnapshot
import com.example.data.MarketOrder
import com.example.data.UiState
import com.example.data.WorkshopType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

data class FarmToast(
    val id: Long,
    val message: String,
    val positive: Boolean = true
)

data class FloatingBurst(
    val id: Long,
    val label: String,
    val anchorKey: String, // e.g., "plot_0", "well", "windmill", "oven", "animal_0"
    val createdAtMs: Long,
    val isWater: Boolean = false
)

class FarmViewModel(
    private val repository: FarmRepository?,
    private val currentUserId: String?
) : ViewModel() {

    private val isCloudBacked: Boolean = repository != null && !currentUserId.isNullOrBlank()

    private val _selectedSeed = MutableStateFlow(CropType.WHEAT)
    val selectedSeed: StateFlow<CropType> = _selectedSeed.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _toast = MutableStateFlow<FarmToast?>(null)
    val toast: StateFlow<FarmToast?> = _toast.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    // Country Escape Water Droplets resource (refills naturally + from Stone Water Well)
    private val _waterDroplets = MutableStateFlow(12)
    val waterDroplets: StateFlow<Int> = _waterDroplets.asStateFlow()

    private val _lastWellDrawMs = MutableStateFlow(0L)
    val lastWellDrawMs: StateFlow<Long> = _lastWellDrawMs.asStateFlow()

    // Country Escape Crafting Workshop Queues (Windmill & Pastry Oven)
    private val _activeCrafts = MutableStateFlow<List<ActiveCraft>>(emptyList())
    val activeCrafts: StateFlow<List<ActiveCraft>> = _activeCrafts.asStateFlow()

    // Floating "+2 Wheat" / "+5 Water" bursts above farm plots & buildings
    private val _bursts = MutableStateFlow<List<FloatingBurst>>(emptyList())
    val bursts: StateFlow<List<FloatingBurst>> = _bursts.asStateFlow()

    // Instant local homestead state when the user launches straight into the farm before signing in
    private val _localSnapshot = MutableStateFlow(createStarterLocalSnapshot())

    private var lastWaterRegenMs = System.currentTimeMillis()

    val farmState: StateFlow<UiState<FarmSnapshot>> = if (repository != null && !currentUserId.isNullOrBlank()) {
        combine(
            repository.observeProfile(currentUserId),
            repository.observePlots(currentUserId),
            repository.observeAnimals(currentUserId),
            repository.observeInventory(currentUserId),
            repository.observeOrders(currentUserId)
        ) { profile, plots, animals, inventoryList, orders ->
            if (profile == null) {
                UiState.Loading
            } else {
                val invMap = inventoryList.associate { it.good to it.quantity }
                UiState.Success(
                    FarmSnapshot(
                        profile = profile,
                        plots = plots,
                        animals = animals,
                        inventory = invMap,
                        orders = orders
                    )
                )
            }
        }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing farm streams", rootError)
                emit(UiState.Error(rootError.message ?: "Could not load your farm"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    } else {
        _localSnapshot
            .map<FarmSnapshot, UiState<FarmSnapshot>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(_localSnapshot.value)
            )
    }

    init {
        if (isCloudBacked) {
            initializeFarmIfNeeded()
        }
        startClockTicker()
    }

    fun retryInitialization() {
        _initError.value = null
        if (isCloudBacked) {
            initializeFarmIfNeeded()
        }
    }

    private fun initializeFarmIfNeeded() {
        val repo = repository ?: return
        val uid = currentUserId ?: return
        viewModelScope.launch {
            val result = repo.ensureStarterFarmInitialized(uid)
            result.onFailure { err ->
                _initError.value = err.localizedMessage ?: "Failed to prepare your homestead"
            }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val now = System.currentTimeMillis()
                _nowMs.value = now

                if (_waterDroplets.value < FarmProgression.MAX_WATER &&
                    (now - lastWaterRegenMs) >= FarmProgression.WATER_REGEN_MS
                ) {
                    _waterDroplets.value = (_waterDroplets.value + 1).coerceAtMost(FarmProgression.MAX_WATER)
                    lastWaterRegenMs = now
                }

                val currentBursts = _bursts.value
                if (currentBursts.any { (now - it.createdAtMs) > 1900L }) {
                    _bursts.value = currentBursts.filter { (now - it.createdAtMs) <= 1900L }
                }
            }
        }
    }

    fun selectSeed(crop: CropType) {
        if (crop != CropType.NONE) {
            _selectedSeed.value = crop
        }
    }

    fun isWellReady(nowMs: Long = _nowMs.value): Boolean =
        (nowMs - _lastWellDrawMs.value) >= FarmProgression.WELL_COOLDOWN_MS

    fun wellCooldownSeconds(nowMs: Long = _nowMs.value): Int {
        val rem = (FarmProgression.WELL_COOLDOWN_MS - (nowMs - _lastWellDrawMs.value)).coerceAtLeast(0L)
        return ((rem + 999L) / 1000L).toInt()
    }

    fun drawFromWaterWell() {
        val now = System.currentTimeMillis()
        if (!isWellReady(now)) {
            showToast("Well refilling — ready in ${wellCooldownSeconds(now)}s", positive = false)
            return
        }
        if (_waterDroplets.value >= FarmProgression.MAX_WATER) {
            showToast("Water buckets are already full (${FarmProgression.MAX_WATER}/${FarmProgression.MAX_WATER})!", positive = false)
            return
        }
        val gained = (FarmProgression.MAX_WATER - _waterDroplets.value)
            .coerceAtMost(FarmProgression.WELL_REFILL_AMOUNT)
        _waterDroplets.value += gained
        _lastWellDrawMs.value = now
        emitBurst("+$gained Water", "well", isWater = true)
        showToast("Drew +$gained Water Droplets from the Stone Well!")
    }

    fun showInfoToast(message: String, positive: Boolean = true) {
        showToast(message, positive)
    }

    private fun emitBurst(label: String, anchorKey: String, isWater: Boolean = false) {
        val now = System.currentTimeMillis()
        val burst = FloatingBurst(
            id = now + _bursts.value.size,
            label = label,
            anchorKey = anchorKey,
            createdAtMs = now,
            isWater = isWater
        )
        _bursts.value = (_bursts.value + burst).takeLast(8)
    }

    private fun showToast(message: String, positive: Boolean = true) {
        val toastId = System.currentTimeMillis()
        _toast.value = FarmToast(id = toastId, message = message, positive = positive)
        viewModelScope.launch {
            delay(2600L)
            if (_toast.value?.id == toastId) {
                _toast.value = null
            }
        }
    }

    private fun currentSnapshot(): FarmSnapshot? =
        (farmState.value as? UiState.Success)?.data

    fun plantSeedInPlot(plot: FarmPlot, crop: CropType) {
        val snap = currentSnapshot() ?: return
        if (plot.crop != CropType.NONE) return
        if (snap.profile.level < crop.unlockLevel) {
            showToast("Reach Lv. ${crop.unlockLevel} to plant ${crop.displayName}", positive = false)
            return
        }
        if (snap.profile.coins < crop.seedCost) {
            showToast("Need ${crop.seedCost} coins for ${crop.displayName}", positive = false)
            return
        }
        _selectedSeed.value = crop
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.plantCrop(uid, plot.id, crop, snap.profile.coins)
                    .onSuccess {
                        emitBurst("-${crop.seedCost}c", "plot_${plot.plotIndex}")
                        showToast("Planted ${crop.displayName}")
                    }
                    .onFailure {
                        showToast(it.localizedMessage ?: "Could not plant crop", positive = false)
                    }
            }
        } else {
            val now = System.currentTimeMillis()
            _localSnapshot.update { cur ->
                cur.copy(
                    profile = cur.profile.copy(coins = (cur.profile.coins - crop.seedCost).coerceAtLeast(0L)),
                    plots = cur.plots.map { p ->
                        if (p.id == plot.id) {
                            p.copy(
                                cropType = crop.name,
                                plantedAtMs = now,
                                growthDurationMs = crop.growthDurationMs,
                                watered = false
                            )
                        } else p
                    }
                )
            }
            emitBurst("-${crop.seedCost}c", "plot_${plot.plotIndex}")
            showToast("Planted ${crop.displayName}")
        }
    }

    fun plantAllEmptyPlots(crop: CropType) {
        val snap = currentSnapshot() ?: return
        if (snap.profile.level < crop.unlockLevel) {
            showToast("Reach Lv. ${crop.unlockLevel} to plant ${crop.displayName}", positive = false)
            return
        }
        val emptyPlots = snap.plots.filter { it.crop == CropType.NONE }
        if (emptyPlots.isEmpty()) {
            showToast("No empty soil plots left!", positive = false)
            return
        }
        _selectedSeed.value = crop
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                var remainingCoins = snap.profile.coins
                var planted = 0
                for (plot in emptyPlots) {
                    if (remainingCoins < crop.seedCost) break
                    val res = repo.plantCrop(uid, plot.id, crop, remainingCoins)
                    if (res.isSuccess) {
                        remainingCoins -= crop.seedCost
                        planted++
                        emitBurst(crop.good?.displayName ?: crop.displayName, "plot_${plot.plotIndex}")
                    }
                }
                if (planted > 0) {
                    showToast("Planted $planted× ${crop.displayName}!")
                } else {
                    showToast("Need ${crop.seedCost} coins to plant ${crop.displayName}", positive = false)
                }
            }
        } else {
            val now = System.currentTimeMillis()
            val affordableCount = (snap.profile.coins / crop.seedCost).toInt().coerceAtMost(emptyPlots.size)
            if (affordableCount <= 0) {
                showToast("Need ${crop.seedCost} coins to plant ${crop.displayName}", positive = false)
                return
            }
            val targetIds = emptyPlots.take(affordableCount).map { it.id }.toSet()
            _localSnapshot.update { cur ->
                cur.copy(
                    profile = cur.profile.copy(
                        coins = (cur.profile.coins - affordableCount * crop.seedCost).coerceAtLeast(0L)
                    ),
                    plots = cur.plots.map { p ->
                        if (p.id in targetIds) {
                            p.copy(
                                cropType = crop.name,
                                plantedAtMs = now,
                                growthDurationMs = crop.growthDurationMs,
                                watered = false
                            )
                        } else p
                    }
                )
            }
            emptyPlots.take(affordableCount).forEach {
                emitBurst(crop.good?.displayName ?: crop.displayName, "plot_${it.plotIndex}")
            }
            showToast("Planted $affordableCount× ${crop.displayName}!")
        }
    }

    fun waterSinglePlot(plot: FarmPlot) {
        val now = System.currentTimeMillis()
        if (plot.crop == CropType.NONE || plot.watered || plot.isReady(now)) return
        if (_waterDroplets.value < 1) {
            showToast("Out of water! Tap the Stone Water Well to refill", positive = false)
            return
        }
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.waterPlots(uid, listOf(plot))
                    .onSuccess { count ->
                        if (count > 0) {
                            _waterDroplets.value = (_waterDroplets.value - 1).coerceAtLeast(0)
                            emitBurst("2× Speed!", "plot_${plot.plotIndex}", isWater = true)
                            showToast("Watered ${plot.crop.displayName} (-1 Water)")
                        }
                    }
                    .onFailure {
                        showToast(it.localizedMessage ?: "Could not water plot", positive = false)
                    }
            }
        } else {
            _localSnapshot.update { cur ->
                cur.copy(
                    plots = cur.plots.map { p ->
                        if (p.id == plot.id) {
                            val elapsed = (now - p.plantedAtMs).coerceAtLeast(0L)
                            val rem = (p.growthDurationMs - elapsed).coerceAtLeast(0L)
                            p.copy(watered = true, growthDurationMs = (elapsed + rem / 2L).coerceIn(1000L, 600000L))
                        } else p
                    }
                )
            }
            _waterDroplets.value = (_waterDroplets.value - 1).coerceAtLeast(0)
            emitBurst("2× Speed!", "plot_${plot.plotIndex}", isWater = true)
            showToast("Watered ${plot.crop.displayName} (-1 Water)")
        }
    }

    fun harvestSinglePlot(plot: FarmPlot) {
        val snap = currentSnapshot() ?: return
        if (!plot.isReady(System.currentTimeMillis())) return
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                val oldLevel = snap.profile.level
                repo.harvestPlots(uid, listOf(plot), snap.profile)
                    .onSuccess { (_, xpGain) ->
                        val newLevel = FarmProgression.computeLevel(snap.profile.xp + xpGain).toLong()
                        val levelUp = if (newLevel > oldLevel) " • Level $newLevel!" else ""
                        val goodName = plot.crop.good?.displayName ?: plot.crop.displayName
                        emitBurst("+${plot.crop.harvestYield} $goodName", "plot_${plot.plotIndex}")
                        showToast("Harvested ${plot.crop.harvestYield}× $goodName (+$xpGain XP)$levelUp")
                    }
                    .onFailure {
                        showToast(it.localizedMessage ?: "Harvest failed", positive = false)
                    }
            }
        } else {
            val good = plot.crop.good ?: return
            val oldLevel = snap.profile.level
            val xpGain = plot.crop.xpReward.toLong()
            val newXp = snap.profile.xp + xpGain
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            _localSnapshot.update { cur ->
                val updatedInv = cur.inventory.toMutableMap()
                updatedInv[good] = (updatedInv[good] ?: 0L) + plot.crop.harvestYield
                cur.copy(
                    profile = cur.profile.copy(
                        xp = newXp,
                        level = newLevel,
                        totalHarvests = cur.profile.totalHarvests + 1L
                    ),
                    plots = cur.plots.map { p ->
                        if (p.id == plot.id) {
                            p.copy(cropType = CropType.NONE.name, plantedAtMs = 0L, growthDurationMs = 0L, watered = false)
                        } else p
                    },
                    inventory = updatedInv
                )
            }
            val levelUp = if (newLevel > oldLevel) " • Level $newLevel!" else ""
            emitBurst("+${plot.crop.harvestYield} ${good.displayName}", "plot_${plot.plotIndex}")
            showToast("Harvested ${plot.crop.harvestYield}× ${good.displayName} (+$xpGain XP)$levelUp")
        }
    }

    fun harvestAllReady() {
        val snap = currentSnapshot() ?: return
        val now = System.currentTimeMillis()
        val ripePlots = snap.plots.filter { it.isReady(now) }
        val readyAnimals = snap.animals.filter { it.isReady(now) }
        val readyCrafts = _activeCrafts.value.filter { it.isReady(now) }

        if (ripePlots.isEmpty() && readyAnimals.isEmpty() && readyCrafts.isEmpty()) {
            showToast("Nothing ready to collect yet — water growing crops!", positive = false)
            return
        }

        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                var harvestedCount = 0
                var collectedAnimals = 0
                var collectedCrafts = 0
                var totalXpGain = 0L
                val oldLevel = snap.profile.level
                var workingProfile = snap.profile

                if (ripePlots.isNotEmpty()) {
                    repo.harvestPlots(uid, ripePlots, workingProfile)
                        .onSuccess { (count, xpGain) ->
                            harvestedCount += count
                            totalXpGain += xpGain
                            ripePlots.forEach {
                                emitBurst("+${it.crop.harvestYield} ${it.crop.good?.displayName ?: ""}", "plot_${it.plotIndex}")
                            }
                            val updatedXp = workingProfile.xp + xpGain
                            workingProfile = workingProfile.copy(
                                xp = updatedXp,
                                level = FarmProgression.computeLevel(updatedXp).toLong(),
                                totalHarvests = workingProfile.totalHarvests + count
                            )
                        }
                }

                readyAnimals.forEachIndexed { idx, animal ->
                    repo.collectAnimalGood(uid, animal, workingProfile)
                        .onSuccess { qty ->
                            collectedAnimals += 1
                            val xpGain = animal.animalSpecies.xpReward.toLong()
                            totalXpGain += xpGain
                            emitBurst("+${qty} ${animal.animalSpecies.good.displayName}", "animal_$idx")
                            val updatedXp = workingProfile.xp + xpGain
                            workingProfile = workingProfile.copy(
                                xp = updatedXp,
                                level = FarmProgression.computeLevel(updatedXp).toLong(),
                                totalHarvests = workingProfile.totalHarvests + qty
                            )
                        }
                }

                readyCrafts.forEach { craft ->
                    repo.claimCraftReward(uid, craft.recipe, workingProfile)
                        .onSuccess {
                            collectedCrafts += 1
                            totalXpGain += craft.recipe.rewardXp.toLong()
                            _activeCrafts.value = _activeCrafts.value.filterNot { it.id == craft.id }
                            val anchor = if (craft.recipe.workshop == WorkshopType.WINDMILL) "windmill" else "oven"
                            emitBurst("+${craft.recipe.rewardCoins}c", anchor)
                            val updatedXp = workingProfile.xp + craft.recipe.rewardXp
                            workingProfile = workingProfile.copy(
                                coins = workingProfile.coins + craft.recipe.rewardCoins,
                                xp = updatedXp,
                                level = FarmProgression.computeLevel(updatedXp).toLong(),
                                totalOrdersCompleted = workingProfile.totalOrdersCompleted + 1
                            )
                        }
                }

                notifyHarvestSummary(oldLevel, snap.profile.xp, totalXpGain, harvestedCount, collectedAnimals, collectedCrafts)
            }
        } else {
            val oldLevel = snap.profile.level
            var totalXpGain = 0L
            var totalCoinsGain = 0L
            var totalHarvestGain = 0L
            var totalOrderGain = 0L
            val ripeIds = ripePlots.map { it.id }.toSet()
            val readyAnimalIds = readyAnimals.map { it.id }.toSet()
            val updatedInv = snap.inventory.toMutableMap()

            ripePlots.forEach { plot ->
                val good = plot.crop.good ?: return@forEach
                updatedInv[good] = (updatedInv[good] ?: 0L) + plot.crop.harvestYield
                totalXpGain += plot.crop.xpReward
                totalHarvestGain += 1L
                emitBurst("+${plot.crop.harvestYield} ${good.displayName}", "plot_${plot.plotIndex}")
            }
            readyAnimals.forEachIndexed { idx, animal ->
                val qty = if (animal.happiness >= 95L) 2L else 1L
                updatedInv[animal.animalSpecies.good] = (updatedInv[animal.animalSpecies.good] ?: 0L) + qty
                totalXpGain += animal.animalSpecies.xpReward
                totalHarvestGain += qty
                emitBurst("+${qty} ${animal.animalSpecies.good.displayName}", "animal_$idx")
            }
            readyCrafts.forEach { craft ->
                totalCoinsGain += craft.recipe.rewardCoins
                totalXpGain += craft.recipe.rewardXp
                totalOrderGain += 1L
                val anchor = if (craft.recipe.workshop == WorkshopType.WINDMILL) "windmill" else "oven"
                emitBurst("+${craft.recipe.rewardCoins}c", anchor)
            }
            val readyCraftIds = readyCrafts.map { it.id }.toSet()
            _activeCrafts.value = _activeCrafts.value.filterNot { it.id in readyCraftIds }

            val newXp = snap.profile.xp + totalXpGain
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            _localSnapshot.update { cur ->
                cur.copy(
                    profile = cur.profile.copy(
                        coins = cur.profile.coins + totalCoinsGain,
                        xp = newXp,
                        level = newLevel,
                        totalHarvests = cur.profile.totalHarvests + totalHarvestGain,
                        totalOrdersCompleted = cur.profile.totalOrdersCompleted + totalOrderGain
                    ),
                    plots = cur.plots.map { p ->
                        if (p.id in ripeIds) {
                            p.copy(cropType = CropType.NONE.name, plantedAtMs = 0L, growthDurationMs = 0L, watered = false)
                        } else p
                    },
                    animals = cur.animals.map { a ->
                        if (a.id in readyAnimalIds) {
                            a.copy(
                                lastCollectedAtMs = now,
                                productionDurationMs = a.animalSpecies.productionDurationMs,
                                fed = false,
                                happiness = (a.happiness - 4L).coerceAtLeast(60L)
                            )
                        } else a
                    },
                    inventory = updatedInv
                )
            }
            notifyHarvestSummary(oldLevel, snap.profile.xp, totalXpGain, ripePlots.size, readyAnimals.size, readyCrafts.size)
        }
    }

    private fun notifyHarvestSummary(
        oldLevel: Long,
        baseXp: Long,
        totalXpGain: Long,
        harvestedCount: Int,
        collectedAnimals: Int,
        collectedCrafts: Int
    ) {
        if (harvestedCount > 0 || collectedAnimals > 0 || collectedCrafts > 0) {
            val newLevel = FarmProgression.computeLevel(baseXp + totalXpGain).toLong()
            val levelUp = if (newLevel > oldLevel) " • Level $newLevel!" else ""
            val summary = buildList {
                if (harvestedCount > 0) add("$harvestedCount crops")
                if (collectedAnimals > 0) add("$collectedAnimals pasture goods")
                if (collectedCrafts > 0) add("$collectedCrafts crafted goods")
            }.joinToString(", ")
            showToast("Collected $summary (+$totalXpGain XP)$levelUp")
        }
    }

    fun waterAllGrowing() {
        val snap = currentSnapshot() ?: return
        val now = System.currentTimeMillis()
        val thirsty = snap.plots.filter { it.crop != CropType.NONE && !it.watered && !it.isReady(now) }
        if (thirsty.isEmpty()) {
            showToast("All growing plots are already watered!", positive = false)
            return
        }
        val availableWater = _waterDroplets.value
        if (availableWater <= 0) {
            showToast("No Water Droplets left — tap the Stone Well!", positive = false)
            return
        }
        val toWater = thirsty.take(availableWater)
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.waterPlots(uid, toWater)
                    .onSuccess { count ->
                        if (count > 0) {
                            _waterDroplets.value = (_waterDroplets.value - count).coerceAtLeast(0)
                            toWater.forEach { emitBurst("Watered!", "plot_${it.plotIndex}", isWater = true) }
                            showToast("Watered $count plots (-$count Water) • 2× Speed!")
                        }
                    }
                    .onFailure {
                        showToast(it.localizedMessage ?: "Could not water plots", positive = false)
                    }
            }
        } else {
            val waterIds = toWater.map { it.id }.toSet()
            _localSnapshot.update { cur ->
                cur.copy(
                    plots = cur.plots.map { p ->
                        if (p.id in waterIds) {
                            val elapsed = (now - p.plantedAtMs).coerceAtLeast(0L)
                            val rem = (p.growthDurationMs - elapsed).coerceAtLeast(0L)
                            p.copy(watered = true, growthDurationMs = (elapsed + rem / 2L).coerceIn(1000L, 600000L))
                        } else p
                    }
                )
            }
            _waterDroplets.value = (_waterDroplets.value - toWater.size).coerceAtLeast(0)
            toWater.forEach { emitBurst("Watered!", "plot_${it.plotIndex}", isWater = true) }
            showToast("Watered ${toWater.size} plots (-${toWater.size} Water) • 2× Speed!")
        }
    }

    fun startCraft(recipe: CraftRecipe) {
        val snap = currentSnapshot() ?: return
        if (snap.profile.level < recipe.unlockLevel) {
            showToast("Unlocks at Level ${recipe.unlockLevel}", positive = false)
            return
        }
        val workshopQueue = _activeCrafts.value.filter { it.recipe.workshop == recipe.workshop }
        if (workshopQueue.size >= 3) {
            showToast("${recipe.workshop.displayName} slots are full (3/3)", positive = false)
            return
        }
        val missing = recipe.ingredients.entries.firstOrNull { (good, need) ->
            (snap.inventory[good] ?: 0L) < need
        }
        if (missing != null) {
            val have = snap.inventory[missing.key] ?: 0L
            showToast("Need ${missing.value - have} more ${missing.key.displayName}", positive = false)
            return
        }

        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.consumeIngredientsForCraft(uid, recipe, snap.inventory)
                    .onSuccess { enqueueActiveCraft(recipe) }
                    .onFailure { showToast(it.localizedMessage ?: "Could not start craft", positive = false) }
            }
        } else {
            _localSnapshot.update { cur ->
                val updatedInv = cur.inventory.toMutableMap()
                recipe.ingredients.forEach { (good, need) ->
                    updatedInv[good] = ((updatedInv[good] ?: 0L) - need).coerceAtLeast(0L)
                }
                cur.copy(inventory = updatedInv)
            }
            enqueueActiveCraft(recipe)
        }
    }

    private fun enqueueActiveCraft(recipe: CraftRecipe) {
        val craft = ActiveCraft(
            id = UUID.randomUUID().toString().take(8),
            recipe = recipe,
            startedAtMs = System.currentTimeMillis()
        )
        _activeCrafts.value = _activeCrafts.value + craft
        val anchor = if (recipe.workshop == WorkshopType.WINDMILL) "windmill" else "oven"
        emitBurst("Crafting…", anchor)
        showToast("Started ${recipe.displayName} (${recipe.craftSeconds}s)")
    }

    fun collectCraft(craft: ActiveCraft) {
        val snap = currentSnapshot() ?: return
        if (!craft.isReady(System.currentTimeMillis())) return
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                val oldLevel = snap.profile.level
                repo.claimCraftReward(uid, craft.recipe, snap.profile)
                    .onSuccess {
                        _activeCrafts.value = _activeCrafts.value.filterNot { it.id == craft.id }
                        val newLevel = FarmProgression.computeLevel(snap.profile.xp + craft.recipe.rewardXp).toLong()
                        val levelUp = if (newLevel > oldLevel) " • Level $newLevel!" else ""
                        val anchor = if (craft.recipe.workshop == WorkshopType.WINDMILL) "windmill" else "oven"
                        emitBurst("+${craft.recipe.rewardCoins}c", anchor)
                        showToast("Sold ${craft.recipe.displayName}! +${craft.recipe.rewardCoins} coins, +${craft.recipe.rewardXp} XP$levelUp")
                    }
                    .onFailure {
                        showToast(it.localizedMessage ?: "Could not collect crafted item", positive = false)
                    }
            }
        } else {
            val oldLevel = snap.profile.level
            val newXp = snap.profile.xp + craft.recipe.rewardXp
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            _localSnapshot.update { cur ->
                cur.copy(
                    profile = cur.profile.copy(
                        coins = cur.profile.coins + craft.recipe.rewardCoins,
                        xp = newXp,
                        level = newLevel,
                        totalOrdersCompleted = cur.profile.totalOrdersCompleted + 1L
                    )
                )
            }
            _activeCrafts.value = _activeCrafts.value.filterNot { it.id == craft.id }
            val levelUp = if (newLevel > oldLevel) " • Level $newLevel!" else ""
            val anchor = if (craft.recipe.workshop == WorkshopType.WINDMILL) "windmill" else "oven"
            emitBurst("+${craft.recipe.rewardCoins}c", anchor)
            showToast("Sold ${craft.recipe.displayName}! +${craft.recipe.rewardCoins} coins, +${craft.recipe.rewardXp} XP$levelUp")
        }
    }

    fun unlockNextPlot() {
        val snap = currentSnapshot() ?: return
        val nextIndex = snap.profile.unlockedPlots.toInt()
        if (nextIndex >= FarmProgression.TOTAL_PLOTS) return
        val cost = FarmProgression.costToUnlockPlot(nextIndex)
        if (snap.profile.coins < cost) {
            showToast("Need $cost coins to expand your field", positive = false)
            return
        }
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.unlockPlot(uid, snap.profile)
                    .onSuccess { total ->
                        emitBurst("Unlocked!", "plot_${total - 1}")
                        showToast("Cleared Plot #$total! Ready for planting")
                    }
                    .onFailure {
                        showToast(it.localizedMessage ?: "Could not unlock plot", positive = false)
                    }
            }
        } else {
            val newPlot = FarmPlot(
                id = "plot_$nextIndex",
                userId = "local",
                plotIndex = nextIndex.toLong(),
                cropType = CropType.NONE.name
            )
            _localSnapshot.update { cur ->
                cur.copy(
                    profile = cur.profile.copy(
                        coins = (cur.profile.coins - cost).coerceAtLeast(0L),
                        unlockedPlots = (nextIndex + 1).toLong()
                    ),
                    plots = cur.plots + newPlot
                )
            }
            emitBurst("Unlocked!", "plot_$nextIndex")
            showToast("Cleared Plot #${nextIndex + 1}! Ready for planting")
        }
    }

    fun adoptAnimal(species: AnimalSpecies) {
        val snap = currentSnapshot() ?: return
        if (snap.profile.level < species.unlockLevel) {
            showToast("Unlocks at Level ${species.unlockLevel}", positive = false)
            return
        }
        if (snap.profile.coins < species.adoptCost) {
            showToast("Need ${species.adoptCost} coins to adopt ${species.displayName}", positive = false)
            return
        }
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.adoptAnimal(uid, species, snap.profile)
                    .onSuccess { showToast("Welcomed ${species.defaultNickname} the ${species.displayName}!") }
                    .onFailure { showToast(it.localizedMessage ?: "Could not adopt animal", positive = false) }
            }
        } else {
            val now = System.currentTimeMillis()
            val newAnimal = FarmAnimal(
                id = "${species.name.lowercase()}_${UUID.randomUUID().toString().take(8)}",
                userId = "local",
                species = species.name,
                nickname = species.defaultNickname,
                happiness = 90L,
                lastCollectedAtMs = now,
                productionDurationMs = species.productionDurationMs,
                fed = false
            )
            _localSnapshot.update { cur ->
                cur.copy(
                    profile = cur.profile.copy(coins = (cur.profile.coins - species.adoptCost).coerceAtLeast(0L)),
                    animals = cur.animals + newAnimal
                )
            }
            showToast("Welcomed ${species.defaultNickname} the ${species.displayName}!")
        }
    }

    fun tendAnimal(animal: FarmAnimal, useWheatFeed: Boolean) {
        val snap = currentSnapshot() ?: return
        val wheatCount = snap.inventory[FarmGood.WHEAT] ?: 0L
        if (useWheatFeed && wheatCount < 1L) {
            showToast("Harvest some Wheat first to feed ${animal.nickname}", positive = false)
            return
        }
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.tendAnimal(uid, animal, useWheatFeed, wheatCount)
                    .onSuccess {
                        val action = if (useWheatFeed) "Fed ${animal.nickname} Wheat!" else "Petted ${animal.nickname}!"
                        showToast("$action Production boosted")
                    }
                    .onFailure { showToast(it.localizedMessage ?: "Could not tend animal", positive = false) }
            }
        } else {
            val now = System.currentTimeMillis()
            val elapsed = (now - animal.lastCollectedAtMs).coerceAtLeast(0L)
            val rem = (animal.productionDurationMs - elapsed).coerceAtLeast(0L)
            val boostFactor = if (useWheatFeed) 0.45 else 0.78
            val newDur = (elapsed + (rem * boostFactor).toLong()).coerceIn(1000L, 600000L)
            val newHappy = (animal.happiness + if (useWheatFeed) 12L else 8L).coerceAtMost(100L)
            _localSnapshot.update { cur ->
                val updatedInv = cur.inventory.toMutableMap()
                if (useWheatFeed) {
                    updatedInv[FarmGood.WHEAT] = (wheatCount - 1L).coerceAtLeast(0L)
                }
                cur.copy(
                    animals = cur.animals.map { a ->
                        if (a.id == animal.id) {
                            a.copy(fed = a.fed || useWheatFeed, happiness = newHappy, productionDurationMs = newDur)
                        } else a
                    },
                    inventory = updatedInv
                )
            }
            val action = if (useWheatFeed) "Fed ${animal.nickname} Wheat!" else "Petted ${animal.nickname}!"
            showToast("$action Production boosted")
        }
    }

    fun collectAnimal(animal: FarmAnimal, animalIndex: Int = 0) {
        val snap = currentSnapshot() ?: return
        val now = System.currentTimeMillis()
        if (!animal.isReady(now)) return
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.collectAnimalGood(uid, animal, snap.profile)
                    .onSuccess { qty ->
                        emitBurst("+${qty} ${animal.animalSpecies.good.displayName}", "animal_$animalIndex")
                        showToast("Collected ${qty}× ${animal.animalSpecies.good.displayName} (+${animal.animalSpecies.xpReward} XP)")
                    }
                    .onFailure { showToast(it.localizedMessage ?: "Could not collect", positive = false) }
            }
        } else {
            val qty = if (animal.happiness >= 95L) 2L else 1L
            val xpGain = animal.animalSpecies.xpReward.toLong()
            val newXp = snap.profile.xp + xpGain
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            _localSnapshot.update { cur ->
                val updatedInv = cur.inventory.toMutableMap()
                updatedInv[animal.animalSpecies.good] = (updatedInv[animal.animalSpecies.good] ?: 0L) + qty
                cur.copy(
                    profile = cur.profile.copy(
                        xp = newXp,
                        level = newLevel,
                        totalHarvests = cur.profile.totalHarvests + qty
                    ),
                    animals = cur.animals.map { a ->
                        if (a.id == animal.id) {
                            a.copy(
                                lastCollectedAtMs = now,
                                productionDurationMs = a.animalSpecies.productionDurationMs,
                                fed = false,
                                happiness = (a.happiness - 4L).coerceAtLeast(60L)
                            )
                        } else a
                    },
                    inventory = updatedInv
                )
            }
            emitBurst("+${qty} ${animal.animalSpecies.good.displayName}", "animal_$animalIndex")
            showToast("Collected ${qty}× ${animal.animalSpecies.good.displayName} (+${animal.animalSpecies.xpReward} XP)")
        }
    }

    fun sellBarnItem(good: FarmGood, sellAll: Boolean) {
        val snap = currentSnapshot() ?: return
        val available = snap.inventory[good] ?: 0L
        if (available <= 0L) return
        val qty = if (sellAll) available else 1L
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.sellBarnItem(uid, good, qty, available, snap.profile)
                    .onSuccess { earned -> showToast("Sold ${qty}× ${good.displayName} for +$earned coins") }
                    .onFailure { showToast(it.localizedMessage ?: "Sale failed", positive = false) }
            }
        } else {
            val earned = qty * good.sellPrice.toLong()
            _localSnapshot.update { cur ->
                val updatedInv = cur.inventory.toMutableMap()
                updatedInv[good] = (available - qty).coerceAtLeast(0L)
                cur.copy(
                    profile = cur.profile.copy(coins = cur.profile.coins + earned),
                    inventory = updatedInv
                )
            }
            showToast("Sold ${qty}× ${good.displayName} for +$earned coins")
        }
    }

    fun deliverOrder(order: MarketOrder) {
        val snap = currentSnapshot() ?: return
        val stock = snap.inventory[order.good] ?: 0L
        if (stock < order.requiredQty) {
            showToast("Need ${order.requiredQty - stock} more ${order.good.displayName}", positive = false)
            return
        }
        val ownedSpecies = snap.animals.map { it.animalSpecies }.toSet()
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                val oldLevel = snap.profile.level
                repo.fulfillOrder(uid, order, stock, snap.profile, ownedSpecies)
                    .onSuccess {
                        val newLevel = FarmProgression.computeLevel(snap.profile.xp + order.rewardXp).toLong()
                        val levelUp = if (newLevel > oldLevel) " • Level $newLevel!" else ""
                        emitBurst("+${order.rewardCoins}c", "orders")
                        showToast("Shipped to ${order.customerName}! +${order.rewardCoins} coins$levelUp")
                    }
                    .onFailure { showToast(it.localizedMessage ?: "Could not deliver order", positive = false) }
            }
        } else {
            val oldLevel = snap.profile.level
            val newXp = snap.profile.xp + order.rewardXp
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            val generated = FarmProgression.generateOrder(newLevel.toInt(), ownedSpecies)
            val replacement = MarketOrder(
                id = "ord_${order.slotIndex}_${UUID.randomUUID().toString().take(8)}",
                userId = "local",
                slotIndex = order.slotIndex,
                customerName = generated.customerName,
                title = generated.title,
                itemKey = generated.itemKey,
                requiredQty = generated.requiredQty.toLong(),
                rewardCoins = generated.rewardCoins.toLong(),
                rewardXp = generated.rewardXp.toLong(),
                status = "OPEN"
            )
            _localSnapshot.update { cur ->
                val updatedInv = cur.inventory.toMutableMap()
                updatedInv[order.good] = (stock - order.requiredQty).coerceAtLeast(0L)
                cur.copy(
                    profile = cur.profile.copy(
                        coins = cur.profile.coins + order.rewardCoins,
                        xp = newXp,
                        level = newLevel,
                        totalOrdersCompleted = cur.profile.totalOrdersCompleted + 1L
                    ),
                    inventory = updatedInv,
                    orders = cur.orders.map { if (it.id == order.id) replacement else it }
                )
            }
            val levelUp = if (newLevel > oldLevel) " • Level $newLevel!" else ""
            emitBurst("+${order.rewardCoins}c", "orders")
            showToast("Shipped to ${order.customerName}! +${order.rewardCoins} coins$levelUp")
        }
    }

    fun renameFarm(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed.length > 40) {
            showToast("Farm name must be 1–40 characters", positive = false)
            return
        }
        val repo = repository
        val uid = currentUserId
        if (repo != null && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                repo.renameFarm(uid, trimmed)
                    .onSuccess { showToast("Renamed farm to $trimmed") }
                    .onFailure { showToast(it.localizedMessage ?: "Rename failed", positive = false) }
            }
        } else {
            _localSnapshot.update { cur -> cur.copy(profile = cur.profile.copy(farmName = trimmed)) }
            showToast("Renamed farm to $trimmed")
        }
    }

    private companion object {
        const val TAG = "FarmVM"
        const val STOP_TIMEOUT_MILLIS = 5000L

        fun createStarterLocalSnapshot(): FarmSnapshot {
            val nowMs = System.currentTimeMillis()
            val plots = (0 until FarmProgression.STARTING_PLOTS).map { idx ->
                when (idx) {
                    0 -> FarmPlot(
                        id = "plot_0",
                        userId = "local",
                        plotIndex = 0L,
                        cropType = CropType.WHEAT.name,
                        plantedAtMs = nowMs - 8000L,
                        growthDurationMs = CropType.WHEAT.growthDurationMs,
                        watered = false
                    )
                    1 -> FarmPlot(
                        id = "plot_1",
                        userId = "local",
                        plotIndex = 1L,
                        cropType = CropType.CARROT.name,
                        plantedAtMs = nowMs - 6000L,
                        growthDurationMs = CropType.CARROT.growthDurationMs,
                        watered = false
                    )
                    else -> FarmPlot(
                        id = "plot_$idx",
                        userId = "local",
                        plotIndex = idx.toLong(),
                        cropType = CropType.NONE.name
                    )
                }
            }
            val starterHen = FarmAnimal(
                id = "hen_starter",
                userId = "local",
                species = AnimalSpecies.HEN.name,
                nickname = AnimalSpecies.HEN.defaultNickname,
                happiness = 88L,
                lastCollectedAtMs = nowMs - 16000L,
                productionDurationMs = AnimalSpecies.HEN.productionDurationMs,
                fed = false
            )
            val starterOrders = listOf(
                MarketOrder(
                    id = "ord_0_local",
                    userId = "local",
                    slotIndex = 0L,
                    customerName = "Marie's Kitchen",
                    title = "Coastal Bakery: Wheat",
                    itemKey = FarmGood.WHEAT.name,
                    requiredQty = 3L,
                    rewardCoins = 32L,
                    rewardXp = 22L,
                    status = "OPEN"
                ),
                MarketOrder(
                    id = "ord_1_local",
                    userId = "local",
                    slotIndex = 1L,
                    customerName = "Eagle Eye Eddie",
                    title = "Harbor Delivery: Carrot",
                    itemKey = FarmGood.CARROT.name,
                    requiredQty = 2L,
                    rewardCoins = 42L,
                    rewardXp = 28L,
                    status = "OPEN"
                ),
                MarketOrder(
                    id = "ord_2_local",
                    userId = "local",
                    slotIndex = 2L,
                    customerName = "Innkeeper Nora",
                    title = "Cove Inn Pantry: Fresh Egg",
                    itemKey = FarmGood.EGG.name,
                    requiredQty = 1L,
                    rewardCoins = 36L,
                    rewardXp = 26L,
                    status = "OPEN"
                )
            )
            return FarmSnapshot(
                profile = FarmProfile(
                    userId = "local",
                    farmName = "Sunmeadow Cove",
                    coins = FarmProgression.STARTING_COINS,
                    xp = 0L,
                    level = 1L,
                    totalHarvests = 0L,
                    totalOrdersCompleted = 0L,
                    unlockedPlots = FarmProgression.STARTING_PLOTS.toLong()
                ),
                plots = plots,
                animals = listOf(starterHen),
                inventory = mapOf(FarmGood.WHEAT to 4L, FarmGood.EGG to 1L),
                orders = starterOrders
            )
        }
    }
}
