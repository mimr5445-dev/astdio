package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.CreationStageScreen
import com.example.ui.screens.ProductionBibleScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.AetherCinemaTheme
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.CharcoalStage
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SmokedVelvet
import com.example.ui.viewmodel.StudioGenerationState
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.UpdateViewModel

private const val ROUTE_STUDIO = "studio"
private const val ROUTE_VAULT = "vault"
private const val ROUTE_UPDATES = "updates"
private const val ROUTE_BIBLE = "bible/{projectId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(SmokedVelvet.toArgb())
        )
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AetherCinemaTheme {
                    AetherStudioApp()
                }
            }
        }
    }
}

@Composable
fun AetherStudioApp(
    viewModel: StudioViewModel = viewModel(),
    updateViewModel: UpdateViewModel = viewModel()
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val promptText by viewModel.promptText.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val selectedAspectRatio by viewModel.selectedAspectRatio.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val voiceRmsLevel by viewModel.voiceRmsLevel.collectAsStateWithLifecycle()
    val latestProject by viewModel.latestProject.collectAsStateWithLifecycle()
    val totalProjectsCount by viewModel.totalProjectsCount.collectAsStateWithLifecycle()
    val vaultItems by viewModel.filteredVaultItems.collectAsStateWithLifecycle()
    val vaultSearchQuery by viewModel.vaultSearchQuery.collectAsStateWithLifecycle()
    val availableVaultGenres by viewModel.availableVaultGenres.collectAsStateWithLifecycle()
    val vaultGenreFilter by viewModel.vaultGenreFilter.collectAsStateWithLifecycle()
    val vaultSortOrder by viewModel.vaultSortOrder.collectAsStateWithLifecycle()
    val selectedProjectBible by viewModel.selectedProjectBible.collectAsStateWithLifecycle()
    val visualNotices by viewModel.visualNotices.collectAsStateWithLifecycle()
    val loadingVisualKeys by viewModel.loadingVisualKeys.collectAsStateWithLifecycle()
    val speakingSceneId by viewModel.speakingSceneId.collectAsStateWithLifecycle()
    val ttsSpeechRate by viewModel.ttsSpeechRate.collectAsStateWithLifecycle()
    val ttsError by viewModel.ttsError.collectAsStateWithLifecycle()
    val sceneExpansionState by viewModel.sceneExpansionState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val userMessage by viewModel.userMessage.collectAsStateWithLifecycle()

    val installedInfo by updateViewModel.installedInfo.collectAsStateWithLifecycle()
    val updateUiState by updateViewModel.uiState.collectAsStateWithLifecycle()
    val configuredRepo by updateViewModel.configuredRepo.collectAsStateWithLifecycle()
    val hasAccessToken by updateViewModel.hasAccessToken.collectAsStateWithLifecycle()
    val lastCheckedAt by updateViewModel.lastCheckedAt.collectAsStateWithLifecycle()
    val cachedUpdateBytes by updateViewModel.cachedBytes.collectAsStateWithLifecycle()
    val hasAvailableUpdate by updateViewModel.hasAvailableUpdate.collectAsStateWithLifecycle()
    val updateStatusMessage by updateViewModel.statusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(generationState) {
        val created = generationState as? StudioGenerationState.Created ?: return@LaunchedEffect
        viewModel.consumeCreatedNavigation()
        navController.navigate("bible/${created.projectId}")
    }

    // Stop active audio capture / playback automatically when leaving its screen (including system back).
    LaunchedEffect(currentRoute) {
        if (currentRoute != ROUTE_STUDIO) {
            viewModel.stopWhisperCapture()
        }
        if (currentRoute != ROUTE_BIBLE) {
            viewModel.stopTableRead()
        }
    }

    LaunchedEffect(userMessage) {
        val message = userMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeUserMessage()
    }

    LaunchedEffect(ttsError) {
        val error = ttsError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(error)
        viewModel.clearTtsError()
    }

    LaunchedEffect(updateStatusMessage) {
        val msg = updateStatusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        updateViewModel.consumeStatusMessage()
    }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openProject: (Long) -> Unit = { projectId ->
        viewModel.selectProject(projectId)
        navController.navigate("bible/$projectId") {
            launchSingleTop = true
        }
    }

    val showTopLevelNav = currentRoute == ROUTE_STUDIO ||
        currentRoute == ROUTE_VAULT ||
        currentRoute == ROUTE_UPDATES
    val vaultBadgeLabel = when {
        totalProjectsCount <= 0 -> null
        totalProjectsCount > 99 -> "99+"
        else -> totalProjectsCount.toString()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (showTopLevelNav && !useRail) {
                        Modifier
                    } else {
                        Modifier.navigationBarsPadding()
                    }
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = CharcoalStage,
                        contentColor = IvoryText,
                        actionColor = BurnishedGold
                    )
                }
            },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        containerColor = SmokedVelvet,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_STUDIO,
                            onClick = { navigateTopLevel(ROUTE_STUDIO) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_STUDIO) {
                                        Icons.Rounded.AutoAwesome
                                    } else {
                                        Icons.Outlined.AutoAwesome
                                    },
                                    contentDescription = stringResource(R.string.nav_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_studio)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = ChampagneShimmer,
                                indicatorColor = BurnishedGold,
                                unselectedIconColor = SilverMist,
                                unselectedTextColor = SilverMist
                            ),
                            modifier = Modifier.testTag("nav_studio_tab")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_VAULT,
                            onClick = { navigateTopLevel(ROUTE_VAULT) },
                            icon = {
                                VaultTabIcon(
                                    selected = currentRoute == ROUTE_VAULT,
                                    badgeLabel = vaultBadgeLabel
                                )
                            },
                            label = { Text(stringResource(R.string.nav_vault)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = ChampagneShimmer,
                                indicatorColor = BurnishedGold,
                                unselectedIconColor = SilverMist,
                                unselectedTextColor = SilverMist
                            ),
                            modifier = Modifier.testTag("nav_vault_tab")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_UPDATES,
                            onClick = { navigateTopLevel(ROUTE_UPDATES) },
                            icon = {
                                UpdatesTabIcon(
                                    selected = currentRoute == ROUTE_UPDATES,
                                    hasUpdate = hasAvailableUpdate
                                )
                            },
                            label = { Text(stringResource(R.string.nav_updates)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = ChampagneShimmer,
                                indicatorColor = BurnishedGold,
                                unselectedIconColor = SilverMist,
                                unselectedTextColor = SilverMist
                            ),
                            modifier = Modifier.testTag("nav_updates_tab")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(
                        containerColor = MidnightSlate,
                        windowInsets = NavigationRailDefaults.windowInsets
                    ) {
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_STUDIO,
                            onClick = { navigateTopLevel(ROUTE_STUDIO) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_STUDIO) {
                                        Icons.Rounded.AutoAwesome
                                    } else {
                                        Icons.Outlined.AutoAwesome
                                    },
                                    contentDescription = stringResource(R.string.nav_studio)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_studio)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = ChampagneShimmer,
                                indicatorColor = BurnishedGold,
                                unselectedIconColor = SilverMist,
                                unselectedTextColor = SilverMist
                            ),
                            modifier = Modifier.testTag("rail_studio_tab")
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_VAULT,
                            onClick = { navigateTopLevel(ROUTE_VAULT) },
                            icon = {
                                VaultTabIcon(
                                    selected = currentRoute == ROUTE_VAULT,
                                    badgeLabel = vaultBadgeLabel
                                )
                            },
                            label = { Text(stringResource(R.string.nav_vault)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = ChampagneShimmer,
                                indicatorColor = BurnishedGold,
                                unselectedIconColor = SilverMist,
                                unselectedTextColor = SilverMist
                            ),
                            modifier = Modifier.testTag("rail_vault_tab")
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_UPDATES,
                            onClick = { navigateTopLevel(ROUTE_UPDATES) },
                            icon = {
                                UpdatesTabIcon(
                                    selected = currentRoute == ROUTE_UPDATES,
                                    hasUpdate = hasAvailableUpdate
                                )
                            },
                            label = { Text(stringResource(R.string.nav_updates)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = ObsidianVoid,
                                selectedTextColor = ChampagneShimmer,
                                indicatorColor = BurnishedGold,
                                unselectedIconColor = SilverMist,
                                unselectedTextColor = SilverMist
                            ),
                            modifier = Modifier.testTag("rail_updates_tab")
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_STUDIO,
                    enterTransition = { fadeIn(animationSpec = tween(220)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                    popExitTransition = { fadeOut(animationSpec = tween(180)) },
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (showTopLevelNav && useRail) {
                                Modifier.navigationBarsPadding()
                            } else {
                                Modifier
                            }
                        )
                ) {
                    composable(ROUTE_STUDIO) {
                        CreationStageScreen(
                            promptText = promptText,
                            selectedGenre = selectedGenre,
                            selectedAspectRatio = selectedAspectRatio,
                            generationState = generationState,
                            voiceState = voiceState,
                            voiceRmsLevel = voiceRmsLevel,
                            latestProject = latestProject,
                            isPlaceholderAiMode = viewModel.isPlaceholderAiMode,
                            contentPadding = innerPadding,
                            onPromptChange = viewModel::updatePrompt,
                            onGenreSelect = viewModel::selectGenre,
                            onAspectRatioSelect = viewModel::selectAspectRatio,
                            onStartWhisper = viewModel::startWhisperCapture,
                            onStopWhisper = viewModel::stopWhisperCapture,
                            onClearVoiceError = viewModel::clearVoiceError,
                            onGenerateClick = viewModel::generateProductionBible,
                            onOpenLatestProject = openProject
                        )
                    }

                    composable(ROUTE_VAULT) {
                        VaultScreen(
                            items = vaultItems,
                            totalProjectsCount = totalProjectsCount,
                            searchQuery = vaultSearchQuery,
                            availableGenres = availableVaultGenres,
                            selectedGenreFilter = vaultGenreFilter,
                            sortOrder = vaultSortOrder,
                            contentPadding = innerPadding,
                            onSearchChange = viewModel::updateVaultSearch,
                            onGenreFilterSelect = viewModel::updateVaultGenreFilter,
                            onSortOrderSelect = viewModel::updateVaultSortOrder,
                            onClearFilters = viewModel::clearVaultFilters,
                            onProjectClick = openProject,
                            onDeleteProject = viewModel::deleteProject,
                            onGoToStudio = { navigateTopLevel(ROUTE_STUDIO) }
                        )
                    }

                    composable(ROUTE_UPDATES) {
                        UpdatesScreen(
                            installedInfo = installedInfo,
                            uiState = updateUiState,
                            configuredRepo = configuredRepo,
                            hasAccessToken = hasAccessToken,
                            lastCheckedAt = lastCheckedAt,
                            cachedBytes = cachedUpdateBytes,
                            contentPadding = innerPadding,
                            canRequestPackageInstalls = updateViewModel::canRequestPackageInstalls,
                            buildInstallUri = updateViewModel::buildInstallUri,
                            releasesPageUrl = updateViewModel::releasesPageUrl,
                            onCheckForUpdates = { updateViewModel.checkForUpdates(silent = false) },
                            onStartDownload = updateViewModel::startUpdateDownload,
                            onStartSessionInstall = updateViewModel::startSessionInstall,
                            onConfirmIntentLaunchFailed = updateViewModel::onConfirmIntentLaunchFailed,
                            onCancelOperation = updateViewModel::cancelActiveOperation,
                            onSaveSource = updateViewModel::saveUpdateSource,
                            onClearToken = updateViewModel::clearAccessToken,
                            onClearCache = updateViewModel::clearUpdateCache,
                            onShowMessage = updateViewModel::postMessage
                        )
                    }

                    composable(
                        route = ROUTE_BIBLE,
                        arguments = listOf(navArgument("projectId") { type = NavType.LongType })
                    ) { backStack ->
                        val projectId = backStack.arguments?.getLong("projectId") ?: 0L
                        LaunchedEffect(projectId) {
                            viewModel.selectProject(projectId)
                        }
                        ProductionBibleScreen(
                            bible = selectedProjectBible,
                            visualNotices = visualNotices,
                            loadingVisualKeys = loadingVisualKeys,
                            speakingSceneId = speakingSceneId,
                            ttsSpeechRate = ttsSpeechRate,
                            sceneExpansionState = sceneExpansionState,
                            exportState = exportState,
                            contentPadding = innerPadding,
                            onBack = {
                                viewModel.stopTableRead()
                                navController.popBackStack()
                            },
                            onShareExportText = viewModel::formatBibleForShare,
                            onExportFormat = viewModel::exportBible,
                            onConsumeExportState = viewModel::consumeExportState,
                            onRequestConceptVisual = viewModel::requestConceptVisual,
                            onDismissVisualNotice = viewModel::dismissVisualNotice,
                            onAttachCharacterImage = viewModel::attachCharacterImage,
                            onAttachEnvironmentImage = viewModel::attachEnvironmentImage,
                            onAttachShotImage = viewModel::attachShotImage,
                            onRemoveCharacterImage = viewModel::removeCharacterImage,
                            onRemoveEnvironmentImage = viewModel::removeEnvironmentImage,
                            onRemoveShotImage = viewModel::removeShotImage,
                            onToggleSceneRead = viewModel::toggleSceneTableRead,
                            onSetTtsSpeechRate = viewModel::setTtsSpeechRate,
                            onExpandScene = viewModel::expandScene,
                            onResetExpansionError = viewModel::resetSceneExpansionError,
                            onShowMessage = viewModel::postUserMessage
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultTabIcon(
    selected: Boolean,
    badgeLabel: String?
) {
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) {
                Icons.Rounded.VideoLibrary
            } else {
                Icons.Outlined.VideoLibrary
            },
            contentDescription = stringResource(R.string.nav_vault)
        )
    }

    if (badgeLabel == null) {
        icon()
    } else {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (selected) ObsidianVoid else BurnishedGold,
                    contentColor = if (selected) ChampagneShimmer else ObsidianVoid
                ) {
                    Text(text = badgeLabel)
                }
            }
        ) {
            icon()
        }
    }
}

@Composable
private fun UpdatesTabIcon(
    selected: Boolean,
    hasUpdate: Boolean
) {
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) {
                Icons.Rounded.SystemUpdate
            } else {
                Icons.Outlined.SystemUpdate
            },
            contentDescription = stringResource(R.string.nav_updates)
        )
    }

    if (!hasUpdate) {
        icon()
    } else {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (selected) ObsidianVoid else BurnishedGold
                )
            }
        ) {
            icon()
        }
    }
}
