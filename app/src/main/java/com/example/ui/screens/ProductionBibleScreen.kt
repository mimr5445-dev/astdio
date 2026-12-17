package com.example.ui.screens

import android.content.ClipData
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
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CharacterProfileEntity
import com.example.data.local.FullProductionBible
import com.example.data.local.ScriptSceneEntity
import com.example.data.local.StoryboardShotEntity
import com.example.data.local.WorldEnvironmentEntity
import com.example.data.repository.VisualAssetType
import com.example.export.ExportFormat
import com.example.ui.components.ColorPaletteSwatches
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.GoldenSpotlightCard
import com.example.ui.components.LtrContent
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.CharcoalStage
import com.example.ui.theme.CrimsonDrama
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SmokedVelvet
import com.example.ui.theme.SoftHairline
import com.example.ui.viewmodel.ExportUiState
import com.example.ui.viewmodel.SceneExpansionState
import com.example.util.ArabicFormatters
import java.io.File
import kotlin.math.abs

private sealed interface VisualAttachTarget {
    data class Character(val id: Long) : VisualAttachTarget
    data class Environment(val id: Long) : VisualAttachTarget
    data class Shot(val id: Long) : VisualAttachTarget
}

private data class LightboxImage(
    val path: String,
    val title: String
)

private data class SpeechRateOption(
    val rate: Float,
    val label: String
)

private val SPEECH_RATE_OPTIONS = listOf(
    SpeechRateOption(0.8f, "0.8×"),
    SpeechRateOption(0.95f, "1.0×"),
    SpeechRateOption(1.2f, "1.2×")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionBibleScreen(
    bible: FullProductionBible?,
    visualNotices: Map<String, String>,
    loadingVisualKeys: Set<String>,
    speakingSceneId: Long?,
    ttsSpeechRate: Float,
    sceneExpansionState: SceneExpansionState,
    exportState: ExportUiState,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onShareExportText: (FullProductionBible) -> String,
    onExportFormat: (FullProductionBible, ExportFormat) -> Unit,
    onConsumeExportState: () -> Unit,
    onRequestConceptVisual: (
        type: VisualAssetType,
        entityId: Long,
        projectId: Long,
        prompt: String,
        aspectRatio: String
    ) -> Unit,
    onDismissVisualNotice: (String) -> Unit,
    onAttachCharacterImage: (characterId: Long, projectId: Long, uri: Uri) -> Unit,
    onAttachEnvironmentImage: (environmentId: Long, projectId: Long, uri: Uri) -> Unit,
    onAttachShotImage: (shotId: Long, projectId: Long, uri: Uri) -> Unit,
    onRemoveCharacterImage: (characterId: Long, projectId: Long) -> Unit,
    onRemoveEnvironmentImage: (environmentId: Long, projectId: Long) -> Unit,
    onRemoveShotImage: (shotId: Long, projectId: Long) -> Unit,
    onToggleSceneRead: (ScriptSceneEntity) -> Unit,
    onSetTtsSpeechRate: (Float) -> Unit,
    onExpandScene: (ScriptSceneEntity, String, String, () -> Unit) -> Unit,
    onResetExpansionError: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val layoutDirection = LocalLayoutDirection.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var activeExpandScene by remember { mutableStateOf<ScriptSceneEntity?>(null) }
    var directorInstruction by remember { mutableStateOf("") }
    var pendingAttachTarget by remember { mutableStateOf<VisualAttachTarget?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }
    var lightboxImage by remember { mutableStateOf<LightboxImage?>(null) }

    val copiedMsg = stringResource(R.string.bible_copied_snackbar)
    val noAppMsg = stringResource(R.string.export_no_app_error)
    val shareTitle = stringResource(R.string.bible_share_export)

    LaunchedEffect(exportState) {
        when (exportState) {
            is ExportUiState.Ready -> {
                val exported = exportState.exportedFile
                showExportSheet = false
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = exported.format.mimeType
                    putExtra(Intent.EXTRA_SUBJECT, exported.displayTitle)
                    putExtra(Intent.EXTRA_STREAM, exported.uri)
                    clipData = ClipData.newRawUri(exported.displayTitle, exported.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val launched = runCatching {
                    context.startActivity(Intent.createChooser(sendIntent, shareTitle))
                }.isSuccess
                if (!launched) {
                    onShowMessage(noAppMsg)
                }
                onConsumeExportState()
            }
            is ExportUiState.Error -> {
                onShowMessage(exportState.message)
                onConsumeExportState()
            }
            else -> Unit
        }
    }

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
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(contentPadding)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .testTag("bible_loading_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.bible_back),
                    tint = IvoryText
                )
            }
            CircularProgressIndicator(
                color = BurnishedGold,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        return
    }

    val project = bible.project
    val sortedScenes = remember(bible.scenes) { bible.scenes.sortedBy { it.sceneNumber } }
    val sortedShots = remember(bible.shots) {
        bible.shots.sortedWith(
            compareBy<StoryboardShotEntity> { ArabicFormatters.extractShotSortKey(it.shotNumber) }
                .thenBy { it.id }
        )
    }
    val totalDurationSeconds = remember(sortedShots) { sortedShots.sumOf { it.durationSeconds } }

    val tabs = listOf(
        stringResource(R.string.tab_vision),
        stringResource(R.string.tab_script),
        stringResource(R.string.tab_world),
        stringResource(R.string.tab_shots)
    )

    val copyToClipboard: (String, String?) -> Unit = { text, customMessage ->
        clipboard.setText(AnnotatedString(text))
        onShowMessage(customMessage ?: copiedMsg)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding()
            ),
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = project.genre,
                            style = MaterialTheme.typography.bodySmall,
                            color = BurnishedGold,
                            maxLines = 1
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAsh
                        )
                        LtrContent {
                            Text(
                                text = project.aspectRatio,
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverMist
                            )
                        }
                        if (totalDurationSeconds > 0) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedAsh
                            )
                            Text(
                                text = ArabicFormatters.formatDuration(totalDurationSeconds),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { showExportSheet = true },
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
                    HorizontalDivider(color = SoftHairline)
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
                0 -> VisionAndMusicTab(
                    bible = bible,
                    totalDurationSeconds = totalDurationSeconds,
                    onCopyColor = { hex ->
                        copyToClipboard(
                            hex,
                            context.getString(R.string.bible_color_copied_snackbar, hex)
                        )
                    }
                )
                1 -> ScriptTab(
                    scenes = sortedScenes,
                    speakingSceneId = speakingSceneId,
                    ttsSpeechRate = ttsSpeechRate,
                    onSetTtsSpeechRate = onSetTtsSpeechRate,
                    onToggleRead = onToggleSceneRead,
                    onCopyScene = { scene ->
                        val text = buildString {
                            appendLine("${ArabicFormatters.formatSceneCode(scene.sceneNumber)} — ${scene.heading}")
                            appendLine()
                            appendLine(scene.actionDescription)
                            appendLine()
                            appendLine(scene.dialogueBlock)
                            appendLine()
                            appendLine(scene.lightingAndAudioCue)
                        }
                        copyToClipboard(text, null)
                    },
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
                    loadingVisualKeys = loadingVisualKeys,
                    onRequestVisual = { type, id, prompt, ratio ->
                        onRequestConceptVisual(type, id, project.id, prompt, ratio)
                    },
                    onDismissNotice = onDismissVisualNotice,
                    onCopyPrompt = { prompt -> copyToClipboard(prompt, null) },
                    onPreviewImage = { path, title -> lightboxImage = LightboxImage(path, title) },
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
                    },
                    onRemoveCharacterPhoto = { charId -> onRemoveCharacterImage(charId, project.id) },
                    onRemoveEnvironmentPhoto = { envId -> onRemoveEnvironmentImage(envId, project.id) }
                )
                3 -> ShotListTab(
                    shots = sortedShots,
                    aspectRatio = project.aspectRatio,
                    totalDurationSeconds = totalDurationSeconds,
                    visualNotices = visualNotices,
                    loadingVisualKeys = loadingVisualKeys,
                    onRequestVisual = { shotId, prompt, ratio ->
                        onRequestConceptVisual(VisualAssetType.SHOT, shotId, project.id, prompt, ratio)
                    },
                    onDismissNotice = onDismissVisualNotice,
                    onCopyPrompt = { prompt -> copyToClipboard(prompt, null) },
                    onPreviewImage = { path, title -> lightboxImage = LightboxImage(path, title) },
                    onAttachShotPhoto = { shotId ->
                        pendingAttachTarget = VisualAttachTarget.Shot(shotId)
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemoveShotPhoto = { shotId -> onRemoveShotImage(shotId, project.id) }
                )
            }
        }
    }

    // Export Format Bottom Sheet (PDF / Markdown / Fountain / Plain Text + Copy)
    if (showExportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val exportingFormat = (exportState as? ExportUiState.Exporting)?.format
        ModalBottomSheet(
            onDismissRequest = {
                if (exportingFormat == null) {
                    showExportSheet = false
                }
            },
            sheetState = sheetState,
            containerColor = SmokedVelvet,
            contentColor = IvoryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.export_sheet_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChampagneShimmer
                )
                Text(
                    text = stringResource(R.string.export_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist
                )
                Spacer(modifier = Modifier.height(4.dp))

                ExportOptionRow(
                    title = stringResource(R.string.export_format_pdf_title),
                    description = stringResource(R.string.export_format_pdf_desc),
                    badge = ExportFormat.PDF.badge,
                    icon = Icons.Rounded.PictureAsPdf,
                    isLoading = exportingFormat == ExportFormat.PDF,
                    enabled = exportingFormat == null,
                    onClick = { onExportFormat(bible, ExportFormat.PDF) },
                    modifier = Modifier.testTag("export_option_pdf")
                )
                ExportOptionRow(
                    title = stringResource(R.string.export_format_md_title),
                    description = stringResource(R.string.export_format_md_desc),
                    badge = ExportFormat.MARKDOWN.badge,
                    icon = Icons.Rounded.Code,
                    isLoading = exportingFormat == ExportFormat.MARKDOWN,
                    enabled = exportingFormat == null,
                    onClick = { onExportFormat(bible, ExportFormat.MARKDOWN) },
                    modifier = Modifier.testTag("export_option_md")
                )
                ExportOptionRow(
                    title = stringResource(R.string.export_format_fountain_title),
                    description = stringResource(R.string.export_format_fountain_desc),
                    badge = ExportFormat.FOUNTAIN.badge,
                    icon = Icons.Rounded.Article,
                    isLoading = exportingFormat == ExportFormat.FOUNTAIN,
                    enabled = exportingFormat == null,
                    onClick = { onExportFormat(bible, ExportFormat.FOUNTAIN) },
                    modifier = Modifier.testTag("export_option_fountain")
                )
                ExportOptionRow(
                    title = stringResource(R.string.export_format_txt_title),
                    description = stringResource(R.string.export_format_txt_desc),
                    badge = ExportFormat.PLAIN_TEXT.badge,
                    icon = Icons.Rounded.Description,
                    isLoading = exportingFormat == ExportFormat.PLAIN_TEXT,
                    enabled = exportingFormat == null,
                    onClick = { onExportFormat(bible, ExportFormat.PLAIN_TEXT) },
                    modifier = Modifier.testTag("export_option_txt")
                )

                HorizontalDivider(
                    color = SoftHairline,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                CompactActionButton(
                    label = stringResource(R.string.export_copy_all_text),
                    icon = Icons.Rounded.ContentCopy,
                    highlighted = true,
                    onClick = {
                        copyToClipboard(onShareExportText(bible), copiedMsg)
                        showExportSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_copy_all_btn")
                )
            }
        }
    }

    // Full-screen Image Preview Lightbox
    lightboxImage?.let { preview ->
        Dialog(
            onDismissRequest = { lightboxImage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.96f))
                    .clickable { lightboxImage = null }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                AsyncImage(
                    model = File(preview.path),
                    contentDescription = preview.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd),
                    shape = CircleShape,
                    color = SmokedVelvet.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, GoldHairline)
                ) {
                    IconButton(onClick = { lightboxImage = null }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = IvoryText
                        )
                    }
                }
                Text(
                    text = preview.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneShimmer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                )
            }
        }
    }

    // Scene Expansion Dialog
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
                            unfocusedTextColor = IvoryText,
                            cursorColor = BurnishedGold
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
private fun ExportOptionRow(
    title: String,
    description: String,
    badge: String,
    icon: ImageVector,
    isLoading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MidnightSlate,
        border = BorderStroke(1.dp, if (isLoading) BurnishedGold else SoftHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BurnishedGold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = BurnishedGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CharcoalStage,
                border = BorderStroke(1.dp, GoldHairline)
            ) {
                LtrContent {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneShimmer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VisionAndMusicTab(
    bible: FullProductionBible,
    totalDurationSeconds: Int,
    onCopyColor: (String) -> Unit
) {
    val p = bible.project
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricPill(
                        label = ArabicFormatters.formatSceneCount(bible.scenes.size),
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        label = ArabicFormatters.formatCharacterCount(bible.characters.size),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricPill(
                        label = ArabicFormatters.formatShotCount(bible.shots.size),
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        label = "${stringResource(R.string.bible_runtime_label)}: ${ArabicFormatters.formatDuration(totalDurationSeconds)}",
                        modifier = Modifier.weight(1f)
                    )
                }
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
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightSlate,
                    border = BorderStroke(1.dp, SoftHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.bible_seed_prompt),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MutedAsh
                        )
                        Text(
                            text = p.originalPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMist
                        )
                    }
                }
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
                Spacer(modifier = Modifier.height(10.dp))
                ColorPaletteSwatches(
                    paletteSummary = p.colorPaletteSummary,
                    onColorClick = onCopyColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
    ttsSpeechRate: Float,
    onSetTtsSpeechRate: (Float) -> Unit,
    onToggleRead: (ScriptSceneEntity) -> Unit,
    onCopyScene: (ScriptSceneEntity) -> Unit,
    onOpenExpand: (ScriptSceneEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact table-read speed control bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SmokedVelvet,
                border = BorderStroke(1.dp, SoftHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.bible_read_speed),
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverMist
                        )
                    }
                    LtrContent {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SPEECH_RATE_OPTIONS.forEach { option ->
                                val selected = abs(ttsSpeechRate - option.rate) < 0.05f
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSetTtsSpeechRate(option.rate) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) BurnishedGold.copy(alpha = 0.2f) else MidnightSlate,
                                    border = BorderStroke(1.dp, if (selected) BurnishedGold else SoftHairline)
                                ) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (selected) ChampagneShimmer else SilverMist,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        items(scenes, key = { it.id }) { scene ->
            val isSpeaking = speakingSceneId == scene.id
            GoldenSpotlightCard(highlighted = isSpeaking) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSpeaking) BurnishedGold else BurnishedGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, GoldHairline)
                    ) {
                        LtrContent {
                            Text(
                                text = ArabicFormatters.formatSceneCode(scene.sceneNumber),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSpeaking) ObsidianVoid else ChampagneShimmer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { onCopyScene(scene) },
                        modifier = Modifier.testTag("copy_scene_${scene.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.bible_copy_scene),
                            tint = SilverMist,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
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

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactActionButton(
                        label = if (isSpeaking) {
                            stringResource(R.string.bible_stop_read)
                        } else {
                            stringResource(R.string.bible_table_read)
                        },
                        icon = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        highlighted = isSpeaking,
                        onClick = { onToggleRead(scene) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("table_read_scene_${scene.id}")
                    )
                    CompactActionButton(
                        label = stringResource(R.string.bible_expand_scene),
                        icon = Icons.Rounded.EditNote,
                        highlighted = false,
                        onClick = { onOpenExpand(scene) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("expand_scene_${scene.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun WorldAndCharactersTab(
    characters: List<CharacterProfileEntity>,
    environments: List<WorldEnvironmentEntity>,
    visualNotices: Map<String, String>,
    loadingVisualKeys: Set<String>,
    onRequestVisual: (VisualAssetType, Long, String, String) -> Unit,
    onDismissNotice: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onPreviewImage: (String, String) -> Unit,
    onAttachCharacterPhoto: (Long) -> Unit,
    onAttachEnvironmentPhoto: (Long) -> Unit,
    onRemoveCharacterPhoto: (Long) -> Unit,
    onRemoveEnvironmentPhoto: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionTitleRow(
                icon = Icons.Rounded.Person,
                title = stringResource(R.string.bible_characters_section),
                count = characters.size
            )
        }
        items(characters, key = { "char_${it.id}" }) { c ->
            val assetKey = VisualAssetType.CHARACTER.assetKey(c.id)
            GoldenSpotlightCard {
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
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = c.appearance, style = MaterialTheme.typography.bodyMedium, color = IvoryText)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "الدافع: ${c.motivation}", style = MaterialTheme.typography.bodySmall, color = SilverMist)
                Text(text = "الأزياء والأدوات: ${c.wardrobeAndProps}", style = MaterialTheme.typography.bodySmall, color = SilverMist)

                VisualConceptFooter(
                    title = c.name,
                    localImagePath = c.localImagePath,
                    imagePrompt = c.imagePrompt,
                    noticeMessage = visualNotices[assetKey],
                    isLoadingVisual = assetKey in loadingVisualKeys,
                    onRequestAiVisual = { onRequestVisual(VisualAssetType.CHARACTER, c.id, c.imagePrompt, "1:1") },
                    onDismissNotice = { onDismissNotice(assetKey) },
                    onCopyPrompt = { onCopyPrompt(c.imagePrompt) },
                    onPreviewImage = { path -> onPreviewImage(path, c.name) },
                    onAttachLocalPhoto = { onAttachCharacterPhoto(c.id) },
                    onRemoveLocalPhoto = { onRemoveCharacterPhoto(c.id) },
                    testTagPrefix = assetKey
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionTitleRow(
                icon = Icons.Rounded.Landscape,
                title = stringResource(R.string.bible_environments_section),
                count = environments.size
            )
        }
        items(environments, key = { "env_${it.id}" }) { env ->
            val assetKey = VisualAssetType.ENVIRONMENT.assetKey(env.id)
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
                    title = env.name,
                    localImagePath = env.localImagePath,
                    imagePrompt = env.imagePrompt,
                    noticeMessage = visualNotices[assetKey],
                    isLoadingVisual = assetKey in loadingVisualKeys,
                    onRequestAiVisual = { onRequestVisual(VisualAssetType.ENVIRONMENT, env.id, env.imagePrompt, "16:9") },
                    onDismissNotice = { onDismissNotice(assetKey) },
                    onCopyPrompt = { onCopyPrompt(env.imagePrompt) },
                    onPreviewImage = { path -> onPreviewImage(path, env.name) },
                    onAttachLocalPhoto = { onAttachEnvironmentPhoto(env.id) },
                    onRemoveLocalPhoto = { onRemoveEnvironmentPhoto(env.id) },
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
    totalDurationSeconds: Int,
    visualNotices: Map<String, String>,
    loadingVisualKeys: Set<String>,
    onRequestVisual: (Long, String, String) -> Unit,
    onDismissNotice: (String) -> Unit,
    onCopyPrompt: (String) -> Unit,
    onPreviewImage: (String, String) -> Unit,
    onAttachShotPhoto: (Long) -> Unit,
    onRemoveShotPhoto: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = SmokedVelvet,
                border = BorderStroke(1.dp, GoldHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.bible_shots_summary)}: ${ArabicFormatters.formatShotCount(shots.size)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneShimmer
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = ArabicFormatters.formatDuration(totalDurationSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = BurnishedGold
                        )
                    }
                }
            }
        }

        items(shots, key = { "shot_${it.id}" }) { shot ->
            val assetKey = VisualAssetType.SHOT.assetKey(shot.id)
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
                            LtrContent {
                                Text(
                                    text = shot.shotNumber,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ObsidianVoid,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = shot.sceneRef,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneShimmer
                        )
                    }

                    LtrContent {
                        Text(
                            text = "${shot.durationSeconds}s • $aspectRatio",
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedGold
                        )
                    }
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
                    title = "${shot.shotNumber} — ${shot.sceneRef}",
                    localImagePath = shot.localImagePath,
                    imagePrompt = shot.imagePrompt,
                    noticeMessage = visualNotices[assetKey],
                    isLoadingVisual = assetKey in loadingVisualKeys,
                    onRequestAiVisual = { onRequestVisual(shot.id, shot.imagePrompt, aspectRatio) },
                    onDismissNotice = { onDismissNotice(assetKey) },
                    onCopyPrompt = { onCopyPrompt(shot.imagePrompt) },
                    onPreviewImage = { path -> onPreviewImage(path, "${shot.shotNumber} — ${shot.framingAndLens}") },
                    onAttachLocalPhoto = { onAttachShotPhoto(shot.id) },
                    onRemoveLocalPhoto = { onRemoveShotPhoto(shot.id) },
                    testTagPrefix = assetKey
                )
            }
        }
    }
}

@Composable
private fun VisualConceptFooter(
    title: String,
    localImagePath: String?,
    imagePrompt: String,
    noticeMessage: String?,
    isLoadingVisual: Boolean,
    onRequestAiVisual: () -> Unit,
    onDismissNotice: () -> Unit,
    onCopyPrompt: () -> Unit,
    onPreviewImage: (String) -> Unit,
    onAttachLocalPhoto: () -> Unit,
    onRemoveLocalPhoto: () -> Unit,
    testTagPrefix: String
) {
    val hasImage = !localImagePath.isNullOrBlank()
    Spacer(modifier = Modifier.height(10.dp))

    if (hasImage && localImagePath != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MidnightSlate)
                .clickable { onPreviewImage(localImagePath) }
        ) {
            AsyncImage(
                model = File(localImagePath),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                shape = CircleShape,
                color = ObsidianVoid.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, SoftHairline)
            ) {
                IconButton(
                    onClick = onRemoveLocalPhoto,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("${testTagPrefix}_remove_photo_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.bible_remove_photo),
                        tint = CrimsonDrama,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                shape = RoundedCornerShape(8.dp),
                color = ObsidianVoid.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, GoldHairline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        tint = ChampagneShimmer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.bible_preview_photo),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryText
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MidnightSlate,
        border = BorderStroke(1.dp, SoftHairline)
    ) {
        Column(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bible_image_prompt_label),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = BurnishedGold
                )
                IconButton(
                    onClick = onCopyPrompt,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("${testTagPrefix}_copy_prompt_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.bible_copy_prompt),
                        tint = SilverMist,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            LtrContent {
                Text(
                    text = imagePrompt,
                    style = MaterialTheme.typography.labelSmall,
                    color = SilverMist,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp)
                )
            }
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
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = noticeMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneShimmer,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissNotice,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_dismiss),
                        tint = SilverMist,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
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
            isLoading = isLoadingVisual,
            onClick = onRequestAiVisual,
            modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_ai_visual_btn")
        )
        CompactActionButton(
            label = if (hasImage) {
                stringResource(R.string.bible_replace_photo)
            } else {
                stringResource(R.string.bible_attach_photo)
            },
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
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !isLoading, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) BurnishedGold.copy(alpha = 0.16f) else MidnightSlate,
        border = BorderStroke(1.dp, if (highlighted) GoldHairline else SoftHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = BurnishedGold,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) ChampagneShimmer else BurnishedGold,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (highlighted) ChampagneShimmer else IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ChampagneShimmer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionTitleRow(
    icon: ImageVector,
    title: String,
    count: Int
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
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MidnightSlate,
            border = BorderStroke(1.dp, GoldHairline)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = ChampagneShimmer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
