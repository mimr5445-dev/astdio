package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.ai.PlaceholderCinemaAiRepository
import com.example.data.local.FilmProjectEntity
import com.example.media.VoiceCaptureState
import com.example.ui.components.AcousticWaveformBars
import com.example.ui.components.AcousticWhisperButton
import com.example.ui.components.CinematicFilterChip
import com.example.ui.components.DirectorViewfinderOverlay
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.GoldenSpotlightCard
import com.example.ui.components.LtrContent
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.CharcoalStage
import com.example.ui.theme.CrimsonDrama
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SmokedVelvet
import com.example.ui.theme.SoftHairline
import com.example.ui.viewmodel.StudioGenerationState
import com.example.util.ArabicFormatters

private enum class StudioInputMode {
    TEXT,
    WHISPER
}

private data class InspirationSpark(
    val prompt: String,
    val suggestedGenre: String
)

private data class AspectRatioOption(
    val value: String,
    val subtitleRes: Int,
    val boxWidth: Dp,
    val boxHeight: Dp
)

private val ASPECT_RATIO_OPTIONS = listOf(
    AspectRatioOption("2.39:1", R.string.studio_ratio_cinema, 24.dp, 11.dp),
    AspectRatioOption("16:9", R.string.studio_ratio_widescreen, 22.dp, 13.dp),
    AspectRatioOption("9:16", R.string.studio_ratio_vertical, 12.dp, 20.dp)
)

private val QUICK_INSPIRATIONS = listOf(
    InspirationSpark(
        prompt = "ساعاتي أعمى يكتشف أن ساعاته تُعيد إحياء ذكريات أصحابها",
        suggestedGenre = "دراما ملحمية"
    ),
    InspirationSpark(
        prompt = "محطة أبحاث مهجورة تحت جليد قمر أوروبا تستقبل رسالة من الأرض قبل ألف عام",
        suggestedGenre = "خيال علمي"
    ),
    InspirationSpark(
        prompt = "مخطوطة مفقودة في قرطبة تفتح بوابة بين زمنين متوازيين",
        suggestedGenre = "ملحمة تاريخية"
    ),
    InspirationSpark(
        prompt = "محقق يتلقى تسجيلات صوتية لمكالمات لم تقع بعد في مدينة لا يتوقف فيها المطر",
        suggestedGenre = "غموض نوار"
    ),
    InspirationSpark(
        prompt = "حارس منارة قديمة يكتشف أن ضوءها يستدعي سفناً من عوالم منسية",
        suggestedGenre = "فانتازيا"
    )
)

@Composable
fun CreationStageScreen(
    promptText: String,
    selectedGenre: String,
    selectedAspectRatio: String,
    generationState: StudioGenerationState,
    voiceState: VoiceCaptureState,
    voiceRmsLevel: Float,
    latestProject: FilmProjectEntity?,
    isPlaceholderAiMode: Boolean,
    contentPadding: PaddingValues,
    onPromptChange: (String) -> Unit,
    onGenreSelect: (String) -> Unit,
    onAspectRatioSelect: (String) -> Unit,
    onStartWhisper: () -> Unit,
    onStopWhisper: () -> Unit,
    onClearVoiceError: () -> Unit,
    onGenerateClick: () -> Unit,
    onOpenLatestProject: (Long) -> Unit
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    var inputMode by rememberSaveable { mutableStateOf(StudioInputMode.TEXT) }
    var noticeDismissed by rememberSaveable { mutableStateOf(false) }
    var permissionDeniedMessage by remember { mutableStateOf<String?>(null) }
    val deniedString = stringResource(R.string.studio_mic_denied_error)

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedMessage = null
            onStartWhisper()
        } else {
            permissionDeniedMessage = deniedString
        }
    }

    val isSynthesizing = generationState is StudioGenerationState.Synthesizing
    val isListening = voiceState is VoiceCaptureState.Listening

    val triggerMicToggle: () -> Unit = {
        onClearVoiceError()
        if (isListening) {
            onStopWhisper()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                permissionDeniedMessage = null
                onStartWhisper()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
                bottom = contentPadding.calculateBottomPadding()
            )
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Edge-to-edge Hero Cinematic Banner bleeding cleanly behind the status bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero_1797474186860),
                    contentDescription = stringResource(R.string.studio_badge),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.35f),
                                    ObsidianVoid.copy(alpha = 0.68f),
                                    ObsidianVoid
                                )
                            )
                        )
                )
                DirectorViewfinderOverlay(
                    aspectRatioLabel = selectedAspectRatio,
                    isRecording = isListening,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BurnishedGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MovieCreation,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.studio_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneShimmer
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MidnightSlate.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            LtrContent {
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("studio_version_badge")
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.studio_hero_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = IvoryText
                    )
                    Text(
                        text = stringResource(R.string.studio_hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AnimatedVisibility(visible = isPlaceholderAiMode && !noticeDismissed) {
                    FirebaseAiNoticeBanner(
                        onDismiss = { noticeDismissed = true }
                    )
                }

                // Quick-resume pill for returning creators
                if (latestProject != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isSynthesizing) {
                                onOpenLatestProject(latestProject.id)
                            }
                            .testTag("resume_latest_project"),
                        shape = RoundedCornerShape(14.dp),
                        color = SmokedVelvet,
                        border = BorderStroke(1.dp, SoftHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BurnishedGold.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.studio_resume_latest),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold
                                )
                                Text(
                                    text = latestProject.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = IvoryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = SilverMist,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Dual-Mode Idea Capture Card (Text Idea OR Voice Whisper)
                GoldenSpotlightCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.studio_prompt_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneShimmer
                        )
                        Text(
                            text = ArabicFormatters.formatCharCount(promptText.length),
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAsh
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Segmented Switcher: Text Idea vs Voice Whisper
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianVoid,
                        border = BorderStroke(1.dp, SoftHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            InputModeTab(
                                label = stringResource(R.string.studio_mode_text),
                                icon = Icons.Rounded.EditNote,
                                selected = inputMode == StudioInputMode.TEXT,
                                onClick = { inputMode = StudioInputMode.TEXT },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_text_tab")
                            )
                            InputModeTab(
                                label = stringResource(R.string.studio_mode_whisper),
                                icon = Icons.Rounded.Mic,
                                selected = inputMode == StudioInputMode.WHISPER,
                                onClick = { inputMode = StudioInputMode.WHISPER },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_whisper_tab")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = inputMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "input_mode_content"
                    ) { mode ->
                        when (mode) {
                            StudioInputMode.TEXT -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    OutlinedTextField(
                                        value = promptText,
                                        onValueChange = onPromptChange,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 132.dp)
                                            .testTag("prompt_input"),
                                        enabled = !isSynthesizing,
                                        placeholder = {
                                            Text(
                                                text = stringResource(R.string.studio_prompt_placeholder),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MutedAsh
                                            )
                                        },
                                        trailingIcon = {
                                            if (promptText.isNotEmpty() && !isSynthesizing) {
                                                IconButton(
                                                    onClick = { onPromptChange("") },
                                                    modifier = Modifier.testTag("clear_prompt_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Clear,
                                                        contentDescription = stringResource(R.string.studio_clear_prompt),
                                                        tint = SilverMist,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MidnightSlate,
                                            unfocusedContainerColor = MidnightSlate.copy(alpha = 0.75f),
                                            focusedBorderColor = BurnishedGold,
                                            unfocusedBorderColor = SoftHairline,
                                            focusedTextColor = IvoryText,
                                            unfocusedTextColor = IvoryText,
                                            cursorColor = BurnishedGold
                                        )
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AcousticWhisperButton(
                                            isListening = isListening,
                                            onClick = triggerMicToggle,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("whisper_button")
                                        )

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MidnightSlate,
                                            border = BorderStroke(1.dp, SoftHairline)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Theaters,
                                                    contentDescription = null,
                                                    tint = BurnishedGold,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                LtrContent {
                                                    Text(
                                                        text = selectedAspectRatio,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = IvoryText
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            StudioInputMode.WHISPER -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    BurnishedGold.copy(alpha = if (isListening) 0.18f else 0.08f),
                                                    MidnightSlate
                                                )
                                            )
                                        )
                                        .border(1.dp, GoldHairline, RoundedCornerShape(18.dp))
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = if (isListening) {
                                            stringResource(R.string.studio_whisper_listening)
                                        } else {
                                            stringResource(R.string.studio_whisper_stage_title)
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampagneShimmer,
                                        textAlign = TextAlign.Center
                                    )

                                    AcousticWaveformBars(
                                        isActive = isListening,
                                        rmsLevel = voiceRmsLevel,
                                        modifier = Modifier.height(40.dp)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isListening) {
                                                    Brush.linearGradient(listOf(DeepBronze, BurnishedGold))
                                                } else {
                                                    Brush.linearGradient(listOf(CharcoalStage, MidnightSlate))
                                                }
                                            )
                                            .border(
                                                width = 1.5.dp,
                                                color = if (isListening) ChampagneShimmer else BurnishedGold,
                                                shape = CircleShape
                                            )
                                            .clickable(enabled = !isSynthesizing, onClick = triggerMicToggle)
                                            .testTag("whisper_stage_orb"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = if (isListening) {
                                                stringResource(R.string.studio_whisper_stop)
                                            } else {
                                                stringResource(R.string.studio_whisper_start)
                                            },
                                            tint = if (isListening) ObsidianVoid else BurnishedGold,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.studio_whisper_stage_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverMist,
                                        textAlign = TextAlign.Center
                                    )

                                    if (promptText.isNotBlank()) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = ObsidianVoid.copy(alpha = 0.65f),
                                            border = BorderStroke(1.dp, SoftHairline)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = promptText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = IvoryText
                                                )
                                                TextButton(
                                                    onClick = { inputMode = StudioInputMode.TEXT },
                                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.studio_whisper_edit_captured),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = BurnishedGold
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                        contentDescription = null,
                                                        tint = BurnishedGold,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = isListening && inputMode == StudioInputMode.TEXT) {
                        Row(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AcousticWaveformBars(
                                isActive = true,
                                rmsLevel = voiceRmsLevel,
                                modifier = Modifier.height(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.studio_whisper_listening),
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneShimmer
                            )
                        }
                    }

                    val voiceErrorText = permissionDeniedMessage
                        ?: (voiceState as? VoiceCaptureState.Error)?.message
                    if (!voiceErrorText.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = DeepCrimson,
                            border = BorderStroke(1.dp, CrimsonDrama.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = voiceErrorText,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Quick Inspiration Sparks (with genre tag matching)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TipsAndUpdates,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.studio_sparks_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = SilverMist
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QUICK_INSPIRATIONS.forEachIndexed { idx, spark ->
                            Surface(
                                modifier = Modifier
                                    .widthIn(min = 190.dp, max = 250.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isSynthesizing) {
                                        onPromptChange(spark.prompt)
                                        onGenreSelect(spark.suggestedGenre)
                                        inputMode = StudioInputMode.TEXT
                                    }
                                    .testTag("spark_chip_$idx"),
                                shape = RoundedCornerShape(14.dp),
                                color = MidnightSlate,
                                border = BorderStroke(1.dp, SoftHairline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = spark.suggestedGenre,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = BurnishedGold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = spark.prompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverMist,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Genre Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.studio_genre_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = SilverMist
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlaceholderCinemaAiRepository.ALL_GENRES.forEach { genre ->
                            CinematicFilterChip(
                                label = genre,
                                selected = selectedGenre == genre,
                                onClick = { onGenreSelect(genre) },
                                modifier = Modifier.testTag("genre_chip_$genre")
                            )
                        }
                    }
                }

                // Aspect Ratio Selector with proportional frame preview
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.studio_ratio_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = SilverMist
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ASPECT_RATIO_OPTIONS.forEach { option ->
                            AspectRatioCard(
                                option = option,
                                selected = selectedAspectRatio == option.value,
                                onClick = { onAspectRatioSelect(option.value) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ratio_chip_${option.value}")
                            )
                        }
                    }
                }

                if (generationState is StudioGenerationState.Error) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = DeepCrimson,
                        border = BorderStroke(1.dp, CrimsonDrama)
                    ) {
                        Text(
                            text = generationState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = isSynthesizing,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val synth = generationState as? StudioGenerationState.Synthesizing
                    val stageText = synth?.stageLabel
                        ?: stringResource(R.string.studio_synthesizing_title)
                    val activeStep = synth?.stepIndex ?: 0
                    GoldenSpotlightCard(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = BurnishedGold,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.studio_synthesizing_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampagneShimmer
                                    )
                                    Text(
                                        text = stageText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverMist
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeat(3) { index ->
                                    val barColor by animateColorAsState(
                                        targetValue = if (index < activeStep) BurnishedGold else CharcoalStage,
                                        label = "synth_step_$index"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(barColor)
                                    )
                                }
                            }
                        }
                    }
                }

                GoldPrimaryButton(
                    text = stringResource(R.string.studio_generate_cta),
                    onClick = onGenerateClick,
                    enabled = !isSynthesizing,
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.testTag("generate_production_button")
                )
            }
        }
    }
}

@Composable
private fun AspectRatioCard(
    option: AspectRatioOption,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) BurnishedGold.copy(alpha = 0.16f) else MidnightSlate,
        label = "ratio_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) BurnishedGold else SoftHairline,
        label = "ratio_border"
    )
    val frameColor by animateColorAsState(
        targetValue = if (selected) ChampagneShimmer else SilverMist,
        label = "ratio_frame"
    )

    Surface(
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier.height(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = option.boxWidth, height = option.boxHeight)
                        .border(1.5.dp, frameColor, RoundedCornerShape(3.dp))
                )
            }
            LtrContent {
                Text(
                    text = option.value,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) ChampagneShimmer else IvoryText
                )
            }
            Text(
                text = stringResource(option.subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) ChampagneShimmer.copy(alpha = 0.85f) else MutedAsh,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InputModeTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) BurnishedGold.copy(alpha = 0.2f) else ObsidianVoid,
        label = "tab_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) ChampagneShimmer else SilverMist,
        label = "tab_fg"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = if (selected) BorderStroke(1.dp, GoldHairline) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) BurnishedGold else SilverMist,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = contentColor
            )
        }
    }
}
