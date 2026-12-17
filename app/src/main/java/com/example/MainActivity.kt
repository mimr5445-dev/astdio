package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.CreationStageScreen
import com.example.ui.screens.ProductionBibleScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.AetherCinemaTheme
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SmokedVelvet
import com.example.ui.viewmodel.StudioGenerationState
import com.example.ui.viewmodel.StudioViewModel

private const val ROUTE_STUDIO = "studio"
private const val ROUTE_VAULT = "vault"
private const val ROUTE_BIBLE = "bible/{projectId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb()),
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
    viewModel: StudioViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val promptText by viewModel.promptText.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val selectedAspectRatio by viewModel.selectedAspectRatio.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val projects by viewModel.filteredProjects.collectAsStateWithLifecycle()
    val vaultSearchQuery by viewModel.vaultSearchQuery.collectAsStateWithLifecycle()
    val selectedProjectBible by viewModel.selectedProjectBible.collectAsStateWithLifecycle()
    val visualNotices by viewModel.visualNotices.collectAsStateWithLifecycle()
    val speakingSceneId by viewModel.speakingSceneId.collectAsStateWithLifecycle()
    val sceneExpansionState by viewModel.sceneExpansionState.collectAsStateWithLifecycle()

    LaunchedEffect(generationState) {
        val created = generationState as? StudioGenerationState.Created ?: return@LaunchedEffect
        viewModel.consumeCreatedNavigation()
        navController.navigate("bible/${created.projectId}")
    }

    val showTopLevelNav = currentRoute == ROUTE_STUDIO || currentRoute == ROUTE_VAULT

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        containerColor = SmokedVelvet,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_STUDIO,
                            onClick = {
                                navController.navigate(ROUTE_STUDIO) {
                                    launchSingleTop = true
                                    popUpTo(ROUTE_STUDIO) { inclusive = false }
                                }
                            },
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
                            onClick = {
                                navController.navigate(ROUTE_VAULT) {
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == ROUTE_VAULT) {
                                        Icons.Rounded.VideoLibrary
                                    } else {
                                        Icons.Outlined.VideoLibrary
                                    },
                                    contentDescription = stringResource(R.string.nav_vault)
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
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(containerColor = MidnightSlate) {
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_STUDIO,
                            onClick = {
                                navController.navigate(ROUTE_STUDIO) {
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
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
                            onClick = {
                                navController.navigate(ROUTE_VAULT) {
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = stringResource(R.string.nav_vault)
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
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_STUDIO,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_STUDIO) {
                        CreationStageScreen(
                            promptText = promptText,
                            selectedGenre = selectedGenre,
                            selectedAspectRatio = selectedAspectRatio,
                            generationState = generationState,
                            voiceState = voiceState,
                            isPlaceholderAiMode = viewModel.isPlaceholderAiMode,
                            contentPadding = innerPadding,
                            onPromptChange = viewModel::updatePrompt,
                            onGenreSelect = viewModel::selectGenre,
                            onAspectRatioSelect = viewModel::selectAspectRatio,
                            onStartWhisper = viewModel::startWhisperCapture,
                            onStopWhisper = viewModel::stopWhisperCapture,
                            onClearVoiceError = viewModel::clearVoiceError,
                            onGenerateClick = viewModel::generateProductionBible
                        )
                    }

                    composable(ROUTE_VAULT) {
                        VaultScreen(
                            projects = projects,
                            searchQuery = vaultSearchQuery,
                            contentPadding = innerPadding,
                            onSearchChange = viewModel::updateVaultSearch,
                            onProjectClick = { projectId ->
                                viewModel.selectProject(projectId)
                                navController.navigate("bible/$projectId")
                            },
                            onDeleteProject = viewModel::deleteProject,
                            onGoToStudio = {
                                navController.navigate(ROUTE_STUDIO) {
                                    launchSingleTop = true
                                }
                            }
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
                            speakingSceneId = speakingSceneId,
                            sceneExpansionState = sceneExpansionState,
                            contentPadding = innerPadding,
                            onBack = {
                                viewModel.stopTableRead()
                                navController.popBackStack()
                            },
                            onShareExport = viewModel::formatBibleForShare,
                            onRequestConceptVisual = viewModel::requestConceptVisual,
                            onAttachCharacterImage = viewModel::attachCharacterImage,
                            onAttachEnvironmentImage = viewModel::attachEnvironmentImage,
                            onAttachShotImage = viewModel::attachShotImage,
                            onToggleSceneRead = viewModel::toggleSceneTableRead,
                            onExpandScene = viewModel::expandScene,
                            onResetExpansionError = viewModel::resetSceneExpansionError
                        )
                    }
                }
            }
        }
    }
}
