package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FullProductionBible
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.WorldEnvironmentEntity
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.GoldenSpotlightCard
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.CharcoalStage
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SmokedVelvet
import com.example.ui.theme.SoftHairline
import com.example.ui.viewmodel.SceneExpansionState
import java.io.File

private sealed interface VisualAttachTarget {
    data class Character(val id: Long) : VisualAttachTarget
    data class Environment(val id: Long) : VisualAttachTarget
    data class Shot(val id: Long) : VisualAttachTarget
}

@Composable
fun ProductionBibleScreen(
    bible: FullProductionBible?,
    visualNotices: Map<String, String>,
    speakingSceneId: Long?,
    sceneExpansionState: SceneExpansionState,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onShareExport: (FullProductionBible) -> String,
    onRequestConceptVisual: (assetKey: String, prompt: String, aspectRatio: String) -> Unit,
    onAttachCharacterImage: (characterId: Long, projectId: Long, uri: Uri) -> Unit,
    onAttachEnvironmentImage: (environmentId: Long, projectId: Long, uri: Uri) -> Unit,
    onAttachShotImage: (shotId: Long, projectId: Long, uri: Uri) -> Unit,
    onToggleSceneRead: (ScriptSceneEntity) -> Unit,
    onExpandScene: (ScriptSceneEntity, String, String, () -> Unit) -> Unit,
    onResetExpansionError: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeExpandScene by remember { mutableStateOf<ScriptSceneEntity?>(null) }
    var directorInstruction by remember { mutableStateOf("") }
    var pendingAttachTarget by remember { mutableStateOf<VisualAttachTarget?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val project = bible?.project ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            when (val target = pendingAttachTarget) {
                is VisualAttachTarget.Character -> onAttachCharacterImage(target.id, project.id, uri)
                is VisualAttachTarget.Environment -> onAttachEnvironmentImage(target.id, project.id, uri)
                is VisualAttachTarget.Shot -> onAttachShotImage(target.id, project.id, uri)
                null -> Unit
            }
        }
        pendingAttachTarget = null
    }

    if (bible == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BurnishedGold)
        }
        return
    }

    val project = bible.project
    val tabs = listOf(
        stringResource(R.string.tab_vision),
        stringResource(R.string.tab_script),
        stringResource(R.string.tab_world),
        stringResource(R.string.tab_shots)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("bible_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.bible_back),
                        tint = IvoryText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText,
                        maxLines = 1
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = project.genre,
                            style = MaterialTheme.typography.bodySmall,
                            color = BurnishedGold
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAsh
                        )
                        Text(
                            text = project.aspectRatio,
                            style = MaterialTheme.typography.labelSmall,
                            color = SilverMist
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val exported = onShareExport(bible)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, project.title)
                            putExtra(Intent.EXTRA_TEXT, exported)
                        }
                        context.startActivity(
                            Intent.createChooser(sendIntent, context.getString(R.string.bible_share_export))
                        )
                    },
                    modifier = Modifier.testTag("bible_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.bible_share_export),
                        tint = BurnishedGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (project.isSamplePreview) {
                FirebaseAiNoticeBanner(
                    compact = true,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianVoid,
                contentColor = ChampagneShimmer,
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    if (selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = BurnishedGold,
                            height = 2.5.dp
                        )
                    }
                },
                divider = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(SoftHairline)
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        modifier = Modifier.testTag("bible_tab_$index"),
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == index) ChampagneShimmer else SilverMist
                            )
                        }
                    )
                }
            }

            when (selectedTab) {
                0 -> VisionAndMusicTab(bible = bible)
                1 -> ScriptTab(
                    scenes = bible.scenes.sortedBy { it.sceneNumber },
                    speakingSceneId = speakingSceneId,
                    onToggleRead = onToggleSceneRead,
                    onOpenExpand = { scene ->
                        onResetExpansionError()
                        directorInstruction = ""
                        activeExpandScene = scene
                    }
                )
                2 -> WorldAndCharactersTab(
                    characters = bible.characters,
                    environments = bible.environments,
                    visualNotices = visualNotices,
                    onRequestVisual = onRequestConceptVisual,
                    onAttachCharacterPhoto = { charId ->
                        pendingAttachTarget = VisualAttachTarget.Character(charId)
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onAttachEnvironmentPhoto = { envId ->
                        pendingAttachTarget = VisualAttachTarget.Environment(envId)
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                3 -> ShotListTab(
                    shots = bible.shots,
                    aspectRatio = project.aspectRatio,
                    visualNotices = visualNotices,
                    onRequestVisual = onRequestConceptVisual,
                    onAttachShotPhoto = { shotId ->
                        pendingAttachTarget = VisualAttachTarget.Shot(shotId)
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        }
    }

    activeExpandScene?.let { scene ->
        AlertDialog(
            onDismissRequest = { activeExpandScene = null },
            containerColor = SmokedVelvet,
            titleContentColor = IvoryText,
            textContentColor = SilverMist,
            title = {
                Text(
                    text = "${stringResource(R.string.bible_expand_scene)} (${scene.sceneNumber})",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = directorInstruction,
                        onValueChange = { directorInstruction = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expand_scene_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.bible_expand_prompt_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedAsh
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MidnightSlate,
                            unfocusedContainerColor = MidnightSlate,
                            focusedBorderColor = BurnishedGold,
                            unfocusedBorderColor = SoftHairline,
                            focusedTextColor = IvoryText,
                            unfocusedTextColor = IvoryText
                        )
                    )
                    if (sceneExpansionState is SceneExpansionState.Error) {
                        Text(
                            text = sceneExpansionState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = directorInstruction.isNotBlank() && sceneExpansionState !is SceneExpansionState.Loading,
                    onClick = {
                        onExpandScene(scene, project.title, directorInstruction) {
                            activeExpandScene = null
                        }
                    },
                    modifier = Modifier.testTag("confirm_expand_scene")
                ) {
                    if (sceneExpansionState is SceneExpansionState.Loading) {
                        CircularProgressIndicator(
                            color = BurnishedGold,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.bible_expand_submit),
                            color = BurnishedGold
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { activeExpandScene = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = SilverMist
                    )
                }
            }
        )
    }
}

@Composable
private fun VisionAndMusicTab(bible: FullProductionBible) {
    val p = bible.project
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPill(
                    label = stringResource(R.string.bible_scenes_count, bible.scenes.size),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = stringResource(R.string.bible_characters_count, bible.characters.size),
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = stringResource(R.string.bible_shots_count, bible.shots.size),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            GoldenSpotlightCard {
                Text(
                    text = stringResource(R.string.bible_logline),
                    style = MaterialTheme.typography.labelLarge,
                    color = BurnishedGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = p.logline,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                        lineHeight = MaterialTheme.typography.headlineLarge.lineHeight
                    ),
                    color = IvoryText
                )
            }
        }
        item {
            GoldenSpotlightCard {
                Text(
                    text = stringResource(R.string.bible_synopsis),
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneShimmer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = p.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SilverMist
                )
            }
        }
        item {
            GoldenSpotlightCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.bible_visual_direction),
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneShimmer
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = p.visualDirection,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightSlate,
                    border = BorderStroke(1.dp, SoftHairline)
                ) {
                    Text(
                        text = p.colorPaletteSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneShimmer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
        item {
            GoldenSpotlightCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.bible_music_direction),
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneShimmer
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = p.musicDirection,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = p.soundDesignNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist
                )
            }
        }
    }
}

@Composable
private fun ScriptTab(
    scenes: List<ScriptSceneEntity>,
    speakingSceneId: Long?,
    onToggleRead: (ScriptSceneEntity) -> Unit,
    onOpenExpand: (ScriptSceneEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(scenes, key = { it.id }) { scene ->
            val isSpeaking = speakingSceneId == scene.id
            GoldenSpotlightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BurnishedGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, GoldHairline)
                    ) {
                        Text(
                            text = "SCENE 0${scene.sceneNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneShimmer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactActionButton(
                            label = if (isSpeaking) stringResource(R.string.bible_stop_read) else stringResource(R.string.bible_table_read),
                            icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            highlighted = isSpeaking,
                            onClick = { onToggleRead(scene) },
                            modifier = Modifier.testTag("table_read_scene_${scene.id}")
                        )
                        CompactActionButton(
                            label = stringResource(R.string.bible_expand_scene),
                            icon = Icons.Rounded.EditNote,
                            highlighted = false,
                            onClick = { onOpenExpand(scene) },
                            modifier = Modifier.testTag("expand_scene_${scene.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = scene.heading,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneShimmer
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = scene.actionDescription,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryText
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightSlate,
                    border = BorderStroke(1.dp, SoftHairline)
                ) {
                    Text(
                        text = scene.dialogueBlock,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = scene.lightingAndAudioCue,
                    style = MaterialTheme.typography.bodySmall,
                    color = BurnishedGold
                )
            }
        }
    }
}

@Composable
private fun WorldAndCharactersTab(
    characters: List<CharacterProfileEntity>,
    environments: List<WorldEnvironmentEntity>,
    visualNotices: Map<String, String>,
    onRequestVisual: (String, String, String) -> Unit,
    onAttachCharacterPhoto: (Long) -> Unit,
    onAttachEnvironmentPhoto: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionTitleRow(
                icon = Icons.Rounded.Person,
                title = stringResource(R.string.bible_characters_section)
            )
        }
        items(characters, key = { "char_${it.id}" }) { c ->
            val assetKey = "char_${c.id}"
            GoldenSpotlightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = c.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampagneShimmer
                        )
                        Text(
                            text = "${c.role} • ${c.archetype}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BurnishedGold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = c.appearance, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "الدافع: ${c.motivation}", style = MaterialTheme.typography.bodySmall, color = SilverMist)
                Text(text = "الأزياء والأدوات: ${c.wardrobeAndProps}", style = MaterialTheme.typography.bodySmall, color = SilverMist)

                VisualConceptFooter(
                    localImagePath = c.localImagePath,
                    imagePrompt = c.imagePrompt,
                    noticeMessage = visualNotices[assetKey],
                    onRequestAiVisual = { onRequestVisual(assetKey, c.imagePrompt, "1:1") },
                    onAttachLocalPhoto = { onAttachCharacterPhoto(c.id) },
                    testTagPrefix = assetKey
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionTitleRow(
                icon = Icons.Rounded.Landscape,
                title = stringResource(R.string.bible_environments_section)
            )
        }
        items(environments, key = { "env_${it.id}" }) { env ->
            val assetKey = "env_${env.id}"
            GoldenSpotlightCard {
                Text(
                    text = env.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneShimmer
                )
                Text(
                    text = env.eraAndWeather,
                    style = MaterialTheme.typography.bodySmall,
                    color = BurnishedGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = env.architecturalDetails, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "الإضاءة: ${env.lightingMood}", style = MaterialTheme.typography.bodySmall, color = SilverMist)

                VisualConceptFooter(
                    localImagePath = env.localImagePath,
                    imagePrompt = env.imagePrompt,
                    noticeMessage = visualNotices[assetKey],
                    onRequestAiVisual = { onRequestVisual(assetKey, env.imagePrompt, "16:9") },
                    onAttachLocalPhoto = { onAttachEnvironmentPhoto(env.id) },
                    testTagPrefix = assetKey
                )
            }
        }
    }
}

@Composable
private fun ShotListTab(
    shots: List<StoryboardShotEntity>,
    aspectRatio: String,
    visualNotices: Map<String, String>,
    onRequestVisual: (String, String, String) -> Unit,
    onAttachShotPhoto: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(shots, key = { "shot_${it.id}" }) { shot ->
            val assetKey = "shot_${shot.id}"
            GoldenSpotlightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BurnishedGold,
                            border = BorderStroke(1.dp, ChampagneShimmer)
                        ) {
                            Text(
                                text = shot.shotNumber,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianVoid,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = shot.sceneRef,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneShimmer
                        )
                    }

                    Text(
                        text = "${shot.durationSeconds}s • $aspectRatio",
                        style = MaterialTheme.typography.labelMedium,
                        color = BurnishedGold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = shot.framingAndLens,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = SilverMist,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = shot.cameraMovement,
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverMist
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = shot.visualAction,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الصوت: ${shot.audioSfx}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist
                )

                VisualConceptFooter(
                    localImagePath = shot.localImagePath,
                    imagePrompt = shot.imagePrompt,
                    noticeMessage = visualNotices[assetKey],
                    onRequestAiVisual = { onRequestVisual(assetKey, shot.imagePrompt, aspectRatio) },
                    onAttachLocalPhoto = { onAttachShotPhoto(shot.id) },
                    testTagPrefix = assetKey
                )
            }
        }
    }
}

@Composable
private fun VisualConceptFooter(
    localImagePath: String?,
    imagePrompt: String,
    noticeMessage: String?,
    onRequestAiVisual: () -> Unit,
    onAttachLocalPhoto: () -> Unit,
    testTagPrefix: String
) {
    Spacer(modifier = Modifier.height(10.dp))

    if (!localImagePath.isNullOrBlank()) {
        AsyncImage(
            model = File(localImagePath),
            contentDescription = imagePrompt,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MidnightSlate,
        border = BorderStroke(1.dp, SoftHairline)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.bible_image_prompt_label),
                style = MaterialTheme.typography.labelSmall,
                color = BurnishedGold
            )
            Text(
                text = imagePrompt,
                style = MaterialTheme.typography.bodySmall,
                color = SilverMist
            )
        }
    }

    if (!noticeMessage.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = CharcoalStage,
            border = BorderStroke(1.dp, GoldHairline)
        ) {
            Text(
                text = noticeMessage,
                style = MaterialTheme.typography.bodySmall,
                color = ChampagneShimmer,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompactActionButton(
            label = stringResource(R.string.bible_generate_visual),
            icon = Icons.Rounded.AutoAwesome,
            highlighted = false,
            onClick = onRequestAiVisual,
            modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_ai_visual_btn")
        )
        CompactActionButton(
            label = stringResource(R.string.bible_attach_photo),
            icon = Icons.Rounded.AddPhotoAlternate,
            highlighted = true,
            onClick = onAttachLocalPhoto,
            modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_attach_photo_btn")
        )
    }
}

@Composable
private fun CompactActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) BurnishedGold.copy(alpha = 0.16f) else MidnightSlate,
        border = BorderStroke(1.dp, if (highlighted) GoldHairline else SoftHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) ChampagneShimmer else BurnishedGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) ChampagneShimmer else IvoryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetricPill(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MidnightSlate,
        border = BorderStroke(1.dp, GoldHairline)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = ChampagneShimmer
            )
        }
    }
}

@Composable
private fun SectionTitleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BurnishedGold,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = IvoryText
        )
    }
}
