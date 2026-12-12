package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutFromFarm
import com.example.data.ActiveCraft
import com.example.data.CropType
import com.example.data.FarmGood
import com.example.data.FarmRepository
import com.example.data.FarmSnapshot
import com.example.data.UiState
import com.example.data.WorkshopType
import com.example.ui.farm.FarmToast
import com.example.ui.farm.FarmViewModel
import com.example.ui.farm.FloatingBurst
import com.example.ui.theme.CountryHudCoral
import com.example.ui.theme.CountryHudEmerald
import com.example.ui.theme.CountryHudIvory
import com.example.ui.theme.SunmeadowTheme
import com.example.ui.world.CountryEscapeCornerControls
import com.example.ui.world.CountryEscapeTopHud
import com.example.ui.world.CountryGrowingPlotPopover
import com.example.ui.world.CountrySeedTrayOverlay
import com.example.ui.world.CountryWorkshopSheet
import com.example.ui.world.FarmSheetTab
import com.example.ui.world.FarmVilleMarketSheet
import com.example.ui.world.FloatingAnimalCareCard
import com.example.ui.world.IsometricFarmCanvas
import com.example.ui.world.WorldTapTarget
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SunmeadowTheme {
                SunmeadowAppRoot()
            }
        }
    }
}

@Composable
private fun SunmeadowAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    // Silently restore returning cloud players without blocking instant farm entry
    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { /* Reactive authStateFlow switches to cloud farm */ },
                onUnauthenticated = { /* Stay directly in playable local coastal farm */ },
                scope = scope
            )
        }
    }

    val sessionKey = currentUser?.uid ?: "local_guest_farm"
    key(sessionKey) {
        FarmVilleWorldShell(currentUserId = currentUser?.uid)
    }
}

@Composable
private fun FarmVilleWorldShell(currentUserId: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sessionKey = currentUserId ?: "local_guest_farm"

    val viewModel: FarmViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                if (currentUserId != null) {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    FarmViewModel(
                        repository = FarmRepository(db),
                        currentUserId = currentUserId
                    )
                } else {
                    // Instant playable farm with zero Firestore reads/writes until signed in
                    FarmViewModel(
                        repository = null,
                        currentUserId = null
                    )
                }
            }
        }
    )

    val farmState by viewModel.farmState.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val selectedSeed by viewModel.selectedSeed.collectAsStateWithLifecycle()
    val waterDroplets by viewModel.waterDroplets.collectAsStateWithLifecycle()
    val activeCrafts by viewModel.activeCrafts.collectAsStateWithLifecycle()
    val bursts by viewModel.bursts.collectAsStateWithLifecycle()
    val toast by viewModel.toast.collectAsStateWithLifecycle()
    val initError by viewModel.initError.collectAsStateWithLifecycle()

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        when (val state = farmState) {
            UiState.Loading -> {
                if (initError != null) {
                    FarmErrorState(
                        message = initError ?: stringResource(R.string.error_load_farm),
                        onRetry = { viewModel.retryInitialization() }
                    )
                } else {
                    FarmLoadingState()
                }
            }

            is UiState.Error -> {
                FarmErrorState(
                    message = state.message,
                    onRetry = { viewModel.retryInitialization() }
                )
            }

            is UiState.Success -> {
                CountryEscapeWorldContent(
                    snapshot = state.data,
                    nowMs = nowMs,
                    selectedSeed = selectedSeed,
                    waterDroplets = waterDroplets,
                    activeCrafts = activeCrafts,
                    bursts = bursts,
                    toast = toast,
                    isSignedIn = currentUserId != null,
                    viewModel = viewModel,
                    onSignIn = {
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                viewModel.showInfoToast("Connected to Google Cloud Save!")
                            },
                            onAuthError = { msg ->
                                viewModel.showInfoToast(msg, positive = false)
                            },
                            scope = scope,
                            onAuthCancelled = { /* Stay seamlessly on the farm */ }
                        )
                    },
                    onSignOut = { signOutFromFarm(credentialManager, scope) }
                )
            }
        }
    }
}

@Composable
private fun CountryEscapeWorldContent(
    snapshot: FarmSnapshot,
    nowMs: Long,
    selectedSeed: CropType,
    waterDroplets: Int,
    activeCrafts: List<ActiveCraft>,
    bursts: List<FloatingBurst>,
    toast: FarmToast?,
    isSignedIn: Boolean,
    viewModel: FarmViewModel,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var selectedPlotIndex by remember { mutableStateOf<Int?>(null) }
    var seedTrayOpen by remember { mutableStateOf(false) }
    var openSheetTab by remember { mutableStateOf<FarmSheetTab?>(null) }
    var openWorkshop by remember { mutableStateOf<WorkshopType?>(null) }
    var selectedAnimalId by remember { mutableStateOf<String?>(null) }

    val selectedPlot = selectedPlotIndex?.let { idx ->
        snapshot.plots.firstOrNull { it.plotIndex.toInt() == idx }
    }
    val selectedAnimal = snapshot.animals.firstOrNull { it.id == selectedAnimalId }
    val selectedAnimalIdx = snapshot.animals.indexOfFirst { it.id == selectedAnimalId }.coerceAtLeast(0)

    val emptyPlots = snapshot.plots.filter { it.crop == CropType.NONE }
    val thirstyCount = snapshot.plots.count { it.crop != CropType.NONE && !it.watered && !it.isReady(nowMs) }
    val readyCount = snapshot.plots.count { it.isReady(nowMs) } +
        snapshot.animals.count { it.isReady(nowMs) } +
        activeCrafts.count { it.isReady(nowMs) }
    val readyOrdersCount = snapshot.orders.count { order ->
        (snapshot.inventory[order.good] ?: 0L) >= order.requiredQty
    }
    val barnItemCount = snapshot.inventory.values.sum()

    val showingGrowingPopover = selectedPlot != null &&
        selectedPlot.crop != CropType.NONE &&
        !selectedPlot.isReady(nowMs) &&
        !seedTrayOpen

    if (openSheetTab != null || openWorkshop != null || selectedAnimal != null || seedTrayOpen || selectedPlotIndex != null) {
        BackHandler {
            when {
                openWorkshop != null -> openWorkshop = null
                openSheetTab != null -> openSheetTab = null
                selectedAnimal != null -> selectedAnimalId = null
                seedTrayOpen -> {
                    seedTrayOpen = false
                    selectedPlotIndex = null
                }
                selectedPlotIndex != null -> selectedPlotIndex = null
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed Sunlit Coastal FarmVille 2: Country Escape World
        IsometricFarmCanvas(
            snapshot = snapshot,
            nowMs = nowMs,
            panOffset = panOffset,
            zoomScale = zoomScale,
            selectedPlotIndex = selectedPlotIndex,
            readyOrdersCount = readyOrdersCount,
            wellReady = viewModel.isWellReady(nowMs),
            wellCooldownSec = viewModel.wellCooldownSeconds(nowMs),
            activeCrafts = activeCrafts,
            bursts = bursts,
            onTransform = { panDelta, zoomFactor ->
                val nextZoom = (zoomScale * zoomFactor).coerceIn(0.75f, 1.85f)
                val maxPan = 360f * nextZoom
                zoomScale = nextZoom
                panOffset = Offset(
                    x = (panOffset.x + panDelta.x).coerceIn(-maxPan, maxPan),
                    y = (panOffset.y + panDelta.y).coerceIn(-maxPan, maxPan)
                )
            },
            onWorldTap = { target ->
                when (target) {
                    is WorldTapTarget.Plot -> {
                        selectedAnimalId = null
                        val unlockedCount = snapshot.profile.unlockedPlots.toInt()
                        if (target.plotIndex < unlockedCount) {
                            val plot = snapshot.plots.firstOrNull { it.plotIndex.toInt() == target.plotIndex }
                            if (plot != null) {
                                when {
                                    plot.isReady(nowMs) -> {
                                        selectedPlotIndex = null
                                        seedTrayOpen = false
                                        viewModel.harvestSinglePlot(plot)
                                    }
                                    plot.crop == CropType.NONE -> {
                                        selectedPlotIndex = target.plotIndex
                                        seedTrayOpen = true
                                    }
                                    else -> {
                                        seedTrayOpen = false
                                        selectedPlotIndex = target.plotIndex
                                    }
                                }
                            }
                        } else if (target.plotIndex == unlockedCount) {
                            selectedPlotIndex = null
                            seedTrayOpen = false
                            viewModel.unlockNextPlot()
                        }
                    }

                    is WorldTapTarget.Animal -> {
                        selectedPlotIndex = null
                        seedTrayOpen = false
                        val tapped = snapshot.animals.firstOrNull { it.id == target.animalId }
                        if (tapped != null) {
                            if (tapped.isReady(nowMs)) {
                                viewModel.collectAnimal(tapped, target.animalIndex)
                                selectedAnimalId = null
                            } else {
                                selectedAnimalId = tapped.id
                            }
                        }
                    }

                    WorldTapTarget.WaterWell -> {
                        selectedPlotIndex = null
                        seedTrayOpen = false
                        selectedAnimalId = null
                        viewModel.drawFromWaterWell()
                    }

                    is WorldTapTarget.Workshop -> {
                        selectedPlotIndex = null
                        seedTrayOpen = false
                        selectedAnimalId = null
                        val readyCraft = activeCrafts.firstOrNull {
                            it.recipe.workshop == target.type && it.isReady(nowMs)
                        }
                        if (readyCraft != null) {
                            viewModel.collectCraft(readyCraft)
                        } else {
                            openWorkshop = target.type
                        }
                    }

                    WorldTapTarget.Barn -> {
                        selectedPlotIndex = null
                        seedTrayOpen = false
                        selectedAnimalId = null
                        openSheetTab = FarmSheetTab.BARN
                    }

                    WorldTapTarget.OrderBoard -> {
                        selectedPlotIndex = null
                        seedTrayOpen = false
                        selectedAnimalId = null
                        openSheetTab = FarmSheetTab.ORDERS
                    }

                    WorldTapTarget.MarketStand -> {
                        selectedPlotIndex = null
                        seedTrayOpen = false
                        selectedAnimalId = null
                        openSheetTab = FarmSheetTab.ANIMALS
                    }

                    WorldTapTarget.EmptyGround -> {
                        selectedPlotIndex = null
                        seedTrayOpen = false
                        selectedAnimalId = null
                    }
                }
            }
        )

        // Bright Sunlit Country Escape Top HUD (Sky-Blue Level Star, Coins, Water Droplets, Settings)
        CountryEscapeTopHud(
            snapshot = snapshot,
            waterDroplets = waterDroplets,
            isSignedIn = isSignedIn,
            onWaterBadgeClick = { viewModel.drawFromWaterWell() },
            onCloudSaveClick = onSignIn,
            onOpenSettings = {
                selectedPlotIndex = null
                selectedAnimalId = null
                seedTrayOpen = false
                openSheetTab = FarmSheetTab.HOMESTEAD
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Floating Toast Feedback Banner
        FarmToastOverlay(
            toast = toast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 72.dp, start = 16.dp, end = 16.dp)
        )

        // Contextual Country Escape Seed Ribbon when tapping an empty plot or Seeds medallion
        CountrySeedTrayOverlay(
            visible = seedTrayOpen,
            targetPlot = selectedPlot?.takeIf { it.crop == CropType.NONE },
            selectedSeed = selectedSeed,
            level = snapshot.profile.level.toInt(),
            coins = snapshot.profile.coins,
            emptyPlotCount = emptyPlots.size,
            onPickSeed = { crop ->
                val target = selectedPlot?.takeIf { it.crop == CropType.NONE }
                    ?: emptyPlots.firstOrNull()
                if (target != null) {
                    viewModel.plantSeedInPlot(target, crop)
                    // Move focus to the next empty plot for effortless rapid planting!
                    val nextEmpty = emptyPlots.firstOrNull { it.id != target.id }
                    selectedPlotIndex = nextEmpty?.plotIndex?.toInt()
                    if (nextEmpty == null) seedTrayOpen = false
                } else {
                    viewModel.selectSeed(crop)
                    seedTrayOpen = false
                }
            },
            onPlantAllEmpty = { crop ->
                viewModel.plantAllEmptyPlots(crop)
                selectedPlotIndex = null
                seedTrayOpen = false
            },
            onDismiss = {
                seedTrayOpen = false
                selectedPlotIndex = null
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 92.dp)
        )

        // Contextual Growing Plot Water Popover
        AnimatedVisibility(
            visible = showingGrowingPopover,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 92.dp)
        ) {
            selectedPlot?.let { plot ->
                CountryGrowingPlotPopover(
                    plot = plot,
                    nowMs = nowMs,
                    waterDroplets = waterDroplets,
                    onWaterPlot = {
                        viewModel.waterSinglePlot(plot)
                        selectedPlotIndex = null
                    },
                    onDrawWell = {
                        viewModel.drawFromWaterWell()
                    },
                    onDismiss = { selectedPlotIndex = null }
                )
            }
        }

        // Floating Animal Care Popover when tapping an animal in the pasture
        AnimatedVisibility(
            visible = selectedAnimal != null,
            enter = slideInVertically { it / 2 } + fadeIn(),
            exit = slideOutVertically { it / 2 } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 92.dp)
        ) {
            selectedAnimal?.let { animal ->
                FloatingAnimalCareCard(
                    animal = animal,
                    nowMs = nowMs,
                    wheatInBarn = snapshot.inventory[FarmGood.WHEAT] ?: 0L,
                    onCollect = {
                        viewModel.collectAnimal(animal, selectedAnimalIdx)
                        selectedAnimalId = null
                    },
                    onFeed = { viewModel.tendAnimal(animal, true) },
                    onPet = { viewModel.tendAnimal(animal, false) },
                    onDismiss = { selectedAnimalId = null }
                )
            }
        }

        // Open-World Country Escape Corner Medallions (Barn, Orders, Recenter | Water, Seeds, Collect, Market)
        CountryEscapeCornerControls(
            barnItemCount = barnItemCount,
            thirstyCount = thirstyCount,
            readyCount = readyCount,
            readyOrdersCount = readyOrdersCount,
            seedTrayOpen = seedTrayOpen,
            onRecenter = {
                panOffset = Offset.Zero
                zoomScale = 1f
            },
            onOpenBarn = {
                selectedPlotIndex = null
                selectedAnimalId = null
                seedTrayOpen = false
                openSheetTab = FarmSheetTab.BARN
            },
            onOpenOrders = {
                selectedPlotIndex = null
                selectedAnimalId = null
                seedTrayOpen = false
                openSheetTab = FarmSheetTab.ORDERS
            },
            onWaterAll = { viewModel.waterAllGrowing() },
            onHarvestAll = { viewModel.harvestAllReady() },
            onToggleSeeds = {
                selectedAnimalId = null
                if (!seedTrayOpen) {
                    selectedPlotIndex = emptyPlots.firstOrNull()?.plotIndex?.toInt()
                } else {
                    selectedPlotIndex = null
                }
                seedTrayOpen = !seedTrayOpen
            },
            onOpenShop = {
                selectedPlotIndex = null
                selectedAnimalId = null
                seedTrayOpen = false
                openSheetTab = FarmSheetTab.ANIMALS
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Windmill & Pastry Oven Artisanal Crafting Sheet
        openWorkshop?.let { workshop ->
            CountryWorkshopSheet(
                workshop = workshop,
                snapshot = snapshot,
                activeCrafts = activeCrafts,
                nowMs = nowMs,
                onStartCraft = viewModel::startCraft,
                onCollectCraft = viewModel::collectCraft,
                onDismiss = { openWorkshop = null }
            )
        }

        // Market / Orders / Barn / Animals / Homestead Drawer
        openSheetTab?.let { tab ->
            FarmVilleMarketSheet(
                initialTab = tab,
                snapshot = snapshot,
                isSignedIn = isSignedIn,
                onDismiss = { openSheetTab = null },
                onDeliverOrder = viewModel::deliverOrder,
                onSellItem = viewModel::sellBarnItem,
                onAdoptAnimal = viewModel::adoptAnimal,
                onRenameFarm = viewModel::renameFarm,
                onSignIn = onSignIn,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun FarmLoadingState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.loading_farm),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FarmErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.error_load_farm),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("retry_farm_button")
        ) {
            Text(text = stringResource(R.string.retry))
        }
    }
}

@Composable
private fun FarmToastOverlay(
    toast: FarmToast?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        toast?.let { current ->
            Surface(
                color = if (current.positive) CountryHudEmerald else CountryHudCoral,
                contentColor = Color.White,
                border = BorderStroke(2.dp, CountryHudIvory),
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = current.message,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}
