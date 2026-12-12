package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FarmRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireAuthorizedUid(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun plotsCol(uid: String) = userDoc(uid).collection("plots")
    private fun animalsCol(uid: String) = userDoc(uid).collection("animals")
    private fun inventoryCol(uid: String) = userDoc(uid).collection("inventory")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")

    fun observeProfile(userId: String): Flow<FarmProfile?> = flow {
        val uid = requireAuthorizedUid(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            FarmProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observePlots(userId: String): Flow<List<FarmPlot>> = flow {
        val uid = requireAuthorizedUid(userId)
        val path = "users/$uid/plots"
        emitAll(
            plotsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(
                        FarmPlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.plotIndex }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAnimals(userId: String): Flow<List<FarmAnimal>> = flow {
        val uid = requireAuthorizedUid(userId)
        val path = "users/$uid/animals"
        emitAll(
            animalsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(
                        FarmAnimal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<List<BarnItem>> = flow {
        val uid = requireAuthorizedUid(userId)
        val path = "users/$uid/inventory"
        emitAll(
            inventoryCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(
                        BarnItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<MarketOrder>> = flow {
        val uid = requireAuthorizedUid(userId)
        val path = "users/$uid/orders"
        emitAll(
            ordersCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.status == "OPEN" }.sortedBy { it.slotIndex }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureStarterFarmInitialized(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireAuthorizedUid(userId)
            val existingProfile = userDoc(uid).get().await()
            if (existingProfile.exists()) {
                return Result.success(Unit)
            }

            val nowMs = System.currentTimeMillis()
            val batch = db.batch()

            // 1. Starter profile
            batch.set(
                userDoc(uid),
                mapOf(
                    "userId" to uid,
                    "farmName" to "Sunmeadow Farm",
                    "coins" to FarmProgression.STARTING_COINS,
                    "xp" to 0L,
                    "level" to 1L,
                    "totalHarvests" to 0L,
                    "totalOrdersCompleted" to 0L,
                    "unlockedPlots" to FarmProgression.STARTING_PLOTS.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 2. Starter 4 unlocked plots (2 already growing so the farm greets the player alive!)
            for (index in 0 until FarmProgression.STARTING_PLOTS) {
                val (crop, plantedMs, durationMs) = when (index) {
                    0 -> Triple(CropType.WHEAT, nowMs - 6000L, CropType.WHEAT.growthDurationMs)
                    1 -> Triple(CropType.CARROT, nowMs - 5000L, CropType.CARROT.growthDurationMs)
                    else -> Triple(CropType.NONE, 0L, 0L)
                }
                batch.set(
                    plotsCol(uid).document("plot_$index"),
                    mapOf(
                        "userId" to uid,
                        "plotIndex" to index.toLong(),
                        "cropType" to crop.name,
                        "plantedAtMs" to plantedMs,
                        "growthDurationMs" to durationMs,
                        "watered" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 3. Starter Meadow Hen
            batch.set(
                animalsCol(uid).document("hen_starter"),
                mapOf(
                    "userId" to uid,
                    "species" to AnimalSpecies.HEN.name,
                    "nickname" to AnimalSpecies.HEN.defaultNickname,
                    "happiness" to 85L,
                    "lastCollectedAtMs" to (nowMs - 15000L),
                    "productionDurationMs" to AnimalSpecies.HEN.productionDurationMs,
                    "fed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 4. Starter barn Wheat
            batch.set(
                inventoryCol(uid).document(FarmGood.WHEAT.name),
                mapOf(
                    "userId" to uid,
                    "itemKey" to FarmGood.WHEAT.name,
                    "quantity" to 3L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 5. Three starter Village Market orders
            val starterOrders = listOf(
                FarmProgression.GeneratedOrder(
                    customerName = "Baker Clara",
                    title = "Morning Bakehouse: Wheat",
                    itemKey = FarmGood.WHEAT.name,
                    requiredQty = 3,
                    rewardCoins = 32,
                    rewardXp = 22
                ),
                FarmProgression.GeneratedOrder(
                    customerName = "Chef Mateo",
                    title = "Country Kitchen: Carrot",
                    itemKey = FarmGood.CARROT.name,
                    requiredQty = 2,
                    rewardCoins = 42,
                    rewardXp = 28
                ),
                FarmProgression.GeneratedOrder(
                    customerName = "Innkeeper Nora",
                    title = "Lantern Inn: Fresh Egg",
                    itemKey = FarmGood.EGG.name,
                    requiredQty = 1,
                    rewardCoins = 36,
                    rewardXp = 26
                )
            )
            starterOrders.forEachIndexed { slot, order ->
                val orderId = "ord_${slot}_${UUID.randomUUID().toString().take(8)}"
                batch.set(
                    ordersCol(uid).document(orderId),
                    mapOf(
                        "userId" to uid,
                        "slotIndex" to slot.toLong(),
                        "customerName" to order.customerName,
                        "title" to order.title,
                        "itemKey" to order.itemKey,
                        "requiredQty" to order.requiredQty.toLong(),
                        "rewardCoins" to order.rewardCoins.toLong(),
                        "rewardXp" to order.rewardXp.toLong(),
                        "status" to "OPEN",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun plantCrop(
        userId: String,
        plotId: String,
        crop: CropType,
        currentCoins: Long
    ): Result<Unit> {
        val path = "users/$userId/plots/$plotId"
        return try {
            val uid = requireAuthorizedUid(userId)
            require(plotId.isNotBlank()) { "Plot ID cannot be blank" }
            require(crop != CropType.NONE) { "Must select a valid crop" }
            require(currentCoins >= crop.seedCost) { "Not enough coins for ${crop.displayName}" }

            val nowMs = System.currentTimeMillis()
            val newCoins = (currentCoins - crop.seedCost).coerceAtLeast(0L)
            val batch = db.batch()
            batch.update(
                plotsCol(uid).document(plotId),
                mapOf(
                    "cropType" to crop.name,
                    "plantedAtMs" to nowMs,
                    "growthDurationMs" to crop.growthDurationMs,
                    "watered" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun waterPlots(userId: String, plots: List<FarmPlot>): Result<Int> {
        val path = "users/$userId/plots"
        return try {
            val uid = requireAuthorizedUid(userId)
            val nowMs = System.currentTimeMillis()
            val targets = plots.filter {
                it.id.isNotBlank() && it.crop != CropType.NONE && !it.watered && !it.isReady(nowMs)
            }
            if (targets.isEmpty()) return Result.success(0)

            val batch = db.batch()
            targets.forEach { plot ->
                val elapsed = (nowMs - plot.plantedAtMs).coerceAtLeast(0L)
                val remaining = (plot.growthDurationMs - elapsed).coerceAtLeast(0L)
                val boostedDuration = (elapsed + remaining / 2L).coerceIn(1000L, 600000L)
                batch.update(
                    plotsCol(uid).document(plot.id),
                    mapOf(
                        "watered" to true,
                        "growthDurationMs" to boostedDuration,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun harvestPlots(
        userId: String,
        plots: List<FarmPlot>,
        profile: FarmProfile
    ): Result<Pair<Int, Long>> {
        val path = "users/$userId/plots"
        return try {
            val uid = requireAuthorizedUid(userId)
            val nowMs = System.currentTimeMillis()
            val ripePlots = plots.filter { it.id.isNotBlank() && it.isReady(nowMs) && it.crop.good != null }
            if (ripePlots.isEmpty()) return Result.success(0 to 0L)

            val yieldsByGood = mutableMapOf<FarmGood, Long>()
            var totalXpGain = 0L
            ripePlots.forEach { plot ->
                val good = plot.crop.good ?: return@forEach
                yieldsByGood[good] = (yieldsByGood[good] ?: 0L) + plot.crop.harvestYield.toLong()
                totalXpGain += plot.crop.xpReward.toLong()
            }

            // Check existing barn documents so create vs update obeys createdAt immutability
            val existingInv = yieldsByGood.keys.associateWith { good ->
                inventoryCol(uid).document(good.name).get().await().exists()
            }

            val newXp = (profile.xp + totalXpGain).coerceAtMost(10000000L)
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            val newHarvests = (profile.totalHarvests + ripePlots.size.toLong()).coerceAtMost(10000000L)

            val batch = db.batch()
            ripePlots.forEach { plot ->
                batch.update(
                    plotsCol(uid).document(plot.id),
                    mapOf(
                        "cropType" to CropType.NONE.name,
                        "plantedAtMs" to 0L,
                        "growthDurationMs" to 0L,
                        "watered" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            yieldsByGood.forEach { (good, delta) ->
                val invRef = inventoryCol(uid).document(good.name)
                if (existingInv[good] == true) {
                    batch.update(
                        invRef,
                        mapOf(
                            "quantity" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        invRef,
                        mapOf(
                            "userId" to uid,
                            "itemKey" to good.name,
                            "quantity" to delta,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.update(
                userDoc(uid),
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalHarvests" to newHarvests,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ripePlots.size to totalXpGain)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unlockPlot(userId: String, profile: FarmProfile): Result<Int> {
        val nextIndex = profile.unlockedPlots.toInt()
        val path = "users/$userId/plots/plot_$nextIndex"
        return try {
            val uid = requireAuthorizedUid(userId)
            require(nextIndex in FarmProgression.STARTING_PLOTS until FarmProgression.TOTAL_PLOTS) {
                "All farm plots are already unlocked"
            }
            val cost = FarmProgression.costToUnlockPlot(nextIndex)
            require(profile.coins >= cost) { "Need $cost coins to clear this plot" }

            val batch = db.batch()
            batch.set(
                plotsCol(uid).document("plot_$nextIndex"),
                mapOf(
                    "userId" to uid,
                    "plotIndex" to nextIndex.toLong(),
                    "cropType" to CropType.NONE.name,
                    "plantedAtMs" to 0L,
                    "growthDurationMs" to 0L,
                    "watered" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "coins" to (profile.coins - cost).coerceAtLeast(0L),
                    "unlockedPlots" to (nextIndex + 1).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(nextIndex + 1)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adoptAnimal(
        userId: String,
        species: AnimalSpecies,
        profile: FarmProfile
    ): Result<Unit> {
        val animalId = "${species.name.lowercase()}_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$userId/animals/$animalId"
        return try {
            val uid = requireAuthorizedUid(userId)
            require(profile.level >= species.unlockLevel) { "Reach Level ${species.unlockLevel} first" }
            require(profile.coins >= species.adoptCost) { "Need ${species.adoptCost} coins" }

            val nowMs = System.currentTimeMillis()
            val batch = db.batch()
            batch.set(
                animalsCol(uid).document(animalId),
                mapOf(
                    "userId" to uid,
                    "species" to species.name,
                    "nickname" to species.defaultNickname,
                    "happiness" to 90L,
                    "lastCollectedAtMs" to nowMs,
                    "productionDurationMs" to species.productionDurationMs,
                    "fed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "coins" to (profile.coins - species.adoptCost).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun tendAnimal(
        userId: String,
        animal: FarmAnimal,
        useWheatFeed: Boolean,
        wheatInBarn: Long
    ): Result<Unit> {
        val path = "users/$userId/animals/${animal.id}"
        return try {
            val uid = requireAuthorizedUid(userId)
            require(animal.id.isNotBlank()) { "Animal ID cannot be blank" }
            if (useWheatFeed) {
                require(wheatInBarn >= 1L) { "No Wheat in barn to feed" }
            }

            val nowMs = System.currentTimeMillis()
            val elapsed = (nowMs - animal.lastCollectedAtMs).coerceAtLeast(0L)
            val remaining = (animal.productionDurationMs - elapsed).coerceAtLeast(0L)
            val boostFactor = if (useWheatFeed) 0.45 else 0.78
            val newDuration = (elapsed + (remaining * boostFactor).toLong())
                .coerceIn(1000L, 600000L)
            val newHappiness = (animal.happiness + if (useWheatFeed) 12L else 8L).coerceAtMost(100L)

            val batch = db.batch()
            batch.update(
                animalsCol(uid).document(animal.id),
                mapOf(
                    "fed" to (animal.fed || useWheatFeed),
                    "happiness" to newHappiness,
                    "productionDurationMs" to newDuration,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (useWheatFeed) {
                batch.update(
                    inventoryCol(uid).document(FarmGood.WHEAT.name),
                    mapOf(
                        "quantity" to (wheatInBarn - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun collectAnimalGood(
        userId: String,
        animal: FarmAnimal,
        profile: FarmProfile
    ): Result<Long> {
        val path = "users/$userId/animals/${animal.id}"
        return try {
            val uid = requireAuthorizedUid(userId)
            require(animal.id.isNotBlank()) { "Animal ID cannot be blank" }
            val species = animal.animalSpecies
            val good = species.good
            val yieldQty = if (animal.happiness >= 95L) 2L else 1L
            val xpGain = species.xpReward.toLong()
            val newXp = (profile.xp + xpGain).coerceAtMost(10000000L)
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            val newHarvests = (profile.totalHarvests + yieldQty).coerceAtMost(10000000L)

            val invRef = inventoryCol(uid).document(good.name)
            val invExists = invRef.get().await().exists()
            val nowMs = System.currentTimeMillis()

            val batch = db.batch()
            batch.update(
                animalsCol(uid).document(animal.id),
                mapOf(
                    "lastCollectedAtMs" to nowMs,
                    "productionDurationMs" to species.productionDurationMs,
                    "fed" to false,
                    "happiness" to (animal.happiness - 4L).coerceAtLeast(60L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (invExists) {
                batch.update(
                    invRef,
                    mapOf(
                        "quantity" to FieldValue.increment(yieldQty),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    invRef,
                    mapOf(
                        "userId" to uid,
                        "itemKey" to good.name,
                        "quantity" to yieldQty,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                userDoc(uid),
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalHarvests" to newHarvests,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(yieldQty)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sellBarnItem(
        userId: String,
        good: FarmGood,
        sellQty: Long,
        currentQty: Long,
        profile: FarmProfile
    ): Result<Long> {
        val path = "users/$userId/inventory/${good.name}"
        return try {
            val uid = requireAuthorizedUid(userId)
            require(sellQty in 1L..currentQty) { "Not enough ${good.displayName} in barn" }
            val earnings = sellQty * good.sellPrice.toLong()
            val newCoins = (profile.coins + earnings).coerceAtMost(10000000L)

            val batch = db.batch()
            batch.update(
                inventoryCol(uid).document(good.name),
                mapOf(
                    "quantity" to (currentQty - sellQty).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "coins" to newCoins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(earnings)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fulfillOrder(
        userId: String,
        order: MarketOrder,
        currentItemQty: Long,
        profile: FarmProfile,
        ownedSpecies: Set<AnimalSpecies>
    ): Result<Unit> {
        val path = "users/$userId/orders/${order.id}"
        return try {
            val uid = requireAuthorizedUid(userId)
            require(order.id.isNotBlank()) { "Order ID cannot be blank" }
            require(currentItemQty >= order.requiredQty) {
                "Need ${order.requiredQty} ${order.good.displayName} to deliver"
            }

            val newXp = (profile.xp + order.rewardXp).coerceAtMost(10000000L)
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            val newCoins = (profile.coins + order.rewardCoins).coerceAtMost(10000000L)
            val newOrdersCompleted = (profile.totalOrdersCompleted + 1L).coerceAtMost(10000000L)

            val nextOrder = FarmProgression.generateOrder(
                level = newLevel.toInt(),
                ownedSpecies = ownedSpecies
            )
            val nextOrderId = "ord_${order.slotIndex}_${UUID.randomUUID().toString().take(8)}"

            val batch = db.batch()
            // Remove fulfilled order & add fresh order for this slot
            batch.delete(ordersCol(uid).document(order.id))
            batch.set(
                ordersCol(uid).document(nextOrderId),
                mapOf(
                    "userId" to uid,
                    "slotIndex" to order.slotIndex,
                    "customerName" to nextOrder.customerName,
                    "title" to nextOrder.title,
                    "itemKey" to nextOrder.itemKey,
                    "requiredQty" to nextOrder.requiredQty.toLong(),
                    "rewardCoins" to nextOrder.rewardCoins.toLong(),
                    "rewardXp" to nextOrder.rewardXp.toLong(),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                inventoryCol(uid).document(order.good.name),
                mapOf(
                    "quantity" to (currentItemQty - order.requiredQty).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc(uid),
                mapOf(
                    "coins" to newCoins,
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalOrdersCompleted" to newOrdersCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun consumeIngredientsForCraft(
        userId: String,
        recipe: CraftRecipe,
        currentInventory: Map<FarmGood, Long>
    ): Result<Unit> {
        val path = "users/$userId/inventory"
        return try {
            val uid = requireAuthorizedUid(userId)
            recipe.ingredients.forEach { (good, need) ->
                val have = currentInventory[good] ?: 0L
                require(have >= need) { "Need $need× ${good.displayName} in Barn" }
            }

            val batch = db.batch()
            recipe.ingredients.forEach { (good, need) ->
                val have = currentInventory[good] ?: 0L
                batch.update(
                    inventoryCol(uid).document(good.name),
                    mapOf(
                        "quantity" to (have - need).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimCraftReward(
        userId: String,
        recipe: CraftRecipe,
        profile: FarmProfile
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireAuthorizedUid(userId)
            val newCoins = (profile.coins + recipe.rewardCoins.toLong()).coerceAtMost(10000000L)
            val newXp = (profile.xp + recipe.rewardXp.toLong()).coerceAtMost(10000000L)
            val newLevel = FarmProgression.computeLevel(newXp).toLong()
            val newOrders = (profile.totalOrdersCompleted + 1L).coerceAtMost(10000000L)

            userDoc(uid).update(
                mapOf(
                    "coins" to newCoins,
                    "xp" to newXp,
                    "level" to newLevel,
                    "totalOrdersCompleted" to newOrders,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameFarm(userId: String, newName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireAuthorizedUid(userId)
            val trimmed = newName.trim()
            require(trimmed.length in 1..40) { "Farm name must be between 1 and 40 characters" }

            userDoc(uid).update(
                mapOf(
                    "farmName" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
