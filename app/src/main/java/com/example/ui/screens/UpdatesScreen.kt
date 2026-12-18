package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.GoldenSpotlightCard
import com.example.ui.components.LtrContent
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.CharcoalStage
import com.example.ui.theme.CrimsonDrama
import com.example.ui.theme.DeepCrimson
import com.example.ui.theme.EmeraldStage
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SoftHairline
import com.example.update.InstalledAppInfo
import com.example.ui.viewmodel.UpdateUiState
import com.example.util.ArabicFormatters
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UpdatesScreen(
    installedInfo: InstalledAppInfo?,
    uiState: UpdateUiState,
    configuredRepo: String,
    hasAccessToken: Boolean,
    lastCheckedAt: Long,
    cachedBytes: Long,
    contentPadding: PaddingValues,
    canRequestPackageInstalls: () -> Boolean,
    buildInstallUri: (File) -> Uri,
    releasesPageUrl: () -> String,
    onCheckForUpdates: () -> Unit,
    onStartDownload: (useDeltaIfAvailable: Boolean) -> Unit,
    onStartSessionInstall: () -> Unit,
    onConfirmIntentLaunchFailed: (Throwable) -> Unit,
    onCancelOperation: () -> Unit,
    onSaveSource: (repo: String, token: String?) -> Unit,
    onClearToken: () -> Unit,
    onClearCache: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val layoutDirection = LocalLayoutDirection.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var canInstall by remember { mutableStateOf(canRequestPackageInstalls()) }
    var sourceExpanded by rememberSaveable { mutableStateOf(false) }
    var repoDraft by rememberSaveable(configuredRepo) { mutableStateOf(configuredRepo) }
    var tokenDraft by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }

    val noBrowserMsg = stringResource(R.string.updates_no_browser_error)
    val installErrorMsg = stringResource(R.string.updates_install_launch_error)
    val copiedMsg = stringResource(R.string.bible_copied_snackbar)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstall = canRequestPackageInstalls()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openUrl: (String) -> Unit = { url ->
        val ok = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.isSuccess
        if (!ok) onShowMessage(noBrowserMsg)
    }

    val openInstallPermissionSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        }
    }

    val readyState = uiState as? UpdateUiState.ReadyToInstall
    LaunchedEffect(readyState?.confirmLaunchNonce, readyState?.pendingConfirmIntent) {
        val confirm = readyState?.pendingConfirmIntent ?: return@LaunchedEffect
        if (readyState.confirmLaunchNonce <= 0) return@LaunchedEffect
        runCatching {
            val launch = Intent(confirm).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(launch)
        }.onFailure { err ->
            onConfirmIntentLaunchFailed(err)
        }
    }

    val startPrimaryInstall: () -> Unit = {
        canInstall = canRequestPackageInstalls()
        if (!canInstall) {
            openInstallPermissionSettings()
        } else {
            onStartSessionInstall()
        }
    }

    val launchFallbackInstaller: (File) -> Unit = { apkFile ->
        canInstall = canRequestPackageInstalls()
        if (!canInstall) {
            openInstallPermissionSettings()
        } else {
            val ok = runCatching {
                val uri = buildInstallUri(apkFile)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    clipData = ClipData.newRawUri(null, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is android.app.Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(intent)
            }.isSuccess
            if (!ok) onShowMessage(installErrorMsg)
        }
    }

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("ar"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.updates_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = IvoryText
                )
                Text(
                    text = stringResource(R.string.updates_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SilverMist
                )
            }

            // Current installed version & signing fingerprint card
            GoldenSpotlightCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = BurnishedGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.updates_current_version),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist
                            )
                            LtrContent {
                                Text(
                                    text = if (installedInfo != null) {
                                        "v${installedInfo.versionName} (Build ${installedInfo.versionCode})"
                                    } else {
                                        "—"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChampagneShimmer
                                )
                            }
                        }
                    }

                    if (installedInfo != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (installedInfo.isDebugBuild) CharcoalStage else EmeraldStage.copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                if (installedInfo.isDebugBuild) GoldHairline else EmeraldStage.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = if (installedInfo.isDebugBuild) BurnishedGold else EmeraldStage,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (installedInfo.isDebugBuild) {
                                        stringResource(R.string.updates_channel_debug)
                                    } else {
                                        stringResource(R.string.updates_channel_release)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (installedInfo.isDebugBuild) ChampagneShimmer else EmeraldStage
                                )
                            }
                        }
                    }
                }

                if (installedInfo != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = SoftHairline)
                    Spacer(modifier = Modifier.height(10.dp))

                    val cert = installedInfo.signingCertSha256
                    if (!cert.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MidnightSlate)
                                .clickable {
                                    clipboard.setText(AnnotatedString(cert))
                                    onShowMessage(copiedMsg)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.updates_signing_fingerprint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedAsh
                                )
                                LtrContent {
                                    Text(
                                        text = cert,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverMist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.updates_copy_fingerprint),
                                tint = SilverMist,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (lastCheckedAt > 0L) {
                                stringResource(
                                    R.string.updates_last_checked,
                                    dateFormatter.format(Date(lastCheckedAt))
                                )
                            } else {
                                stringResource(R.string.updates_never_checked)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedAsh
                        )
                        if (installedInfo.apkSizeBytes > 0L) {
                            LtrContent {
                                Text(
                                    text = ArabicFormatters.formatBytes(installedInfo.apkSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedAsh
                                )
                            }
                        }
                    }
                }
            }

            // Active Update State Card
            when (uiState) {
                UpdateUiState.Idle -> {
                    GoldenSpotlightCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.updates_idle_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneShimmer
                            )
                            Text(
                                text = stringResource(R.string.updates_idle_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMist
                            )
                            GoldPrimaryButton(
                                text = stringResource(R.string.updates_check_now),
                                onClick = onCheckForUpdates,
                                icon = Icons.Rounded.Refresh,
                                modifier = Modifier.testTag("updates_check_button")
                            )
                        }
                    }
                }

                UpdateUiState.Checking -> {
                    GoldenSpotlightCard(highlighted = true) {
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
                                    text = stringResource(R.string.updates_checking_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneShimmer
                                )
                                LtrContent {
                                    Text(
                                        text = configuredRepo,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverMist
                                    )
                                }
                            }
                        }
                    }
                }

                is UpdateUiState.UpToDate -> {
                    GoldenSpotlightCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldStage,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.updates_up_to_date_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText
                                    )
                                    Text(
                                        text = stringResource(R.string.updates_up_to_date_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverMist
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onCheckForUpdates,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GoldHairline)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.updates_recheck),
                                    color = ChampagneShimmer
                                )
                            }
                        }
                    }
                }

                UpdateUiState.NoReleasesYet -> {
                    GoldenSpotlightCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.updates_no_releases_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneShimmer
                            )
                            Text(
                                text = stringResource(R.string.updates_no_releases_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SilverMist
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCheckForUpdates,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, GoldHairline)
                                ) {
                                    Text(
                                        text = stringResource(R.string.updates_recheck),
                                        color = ChampagneShimmer
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openUrl(releasesPageUrl()) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SoftHairline)
                                ) {
                                    Text(
                                        text = stringResource(R.string.updates_open_browser),
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                is UpdateUiState.Available -> {
                    val manifest = uiState.manifest
                    val patch = uiState.matchingPatch
                    val fullSize = manifest.apk.sizeBytes

                    GoldenSpotlightCard(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.updates_available_badge),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BurnishedGold
                                    )
                                    LtrContent {
                                        Text(
                                            text = "v${manifest.versionName} • Build ${manifest.versionCode}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = IvoryText
                                        )
                                    }
                                }
                            }

                            if (!uiState.signatureCompatible) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = DeepCrimson,
                                    border = BorderStroke(1.dp, CrimsonDrama)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Warning,
                                            contentDescription = null,
                                            tint = CrimsonDrama,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.updates_signature_mismatch_warning),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IvoryText
                                        )
                                    }
                                }
                            }

                            if (patch != null) {
                                val savedPct = ArabicFormatters.formatSavingsPercent(patch.sizeBytes, fullSize)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = EmeraldStage.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, EmeraldStage.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = EmeraldStage,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = stringResource(R.string.updates_delta_badge_title),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = EmeraldStage
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.updates_delta_savings,
                                                    ArabicFormatters.formatBytes(patch.sizeBytes),
                                                    ArabicFormatters.formatBytes(fullSize),
                                                    savedPct
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = IvoryText
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = stringResource(
                                        R.string.updates_full_package_note,
                                        ArabicFormatters.formatBytes(fullSize)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SilverMist
                                )
                            }

                            if (manifest.releaseNotes.isNotBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MidnightSlate,
                                    border = BorderStroke(1.dp, SoftHairline)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.updates_release_notes),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ChampagneShimmer
                                        )
                                        Text(
                                            text = manifest.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SilverMist
                                        )
                                    }
                                }
                            }

                            GoldPrimaryButton(
                                text = if (patch != null) {
                                    stringResource(
                                        R.string.updates_download_delta_cta,
                                        ArabicFormatters.formatBytes(patch.sizeBytes)
                                    )
                                } else {
                                    stringResource(
                                        R.string.updates_download_full_cta,
                                        ArabicFormatters.formatBytes(fullSize)
                                    )
                                },
                                onClick = { onStartDownload(patch != null) },
                                icon = Icons.Rounded.Download,
                                modifier = Modifier.testTag("updates_download_primary_btn")
                            )

                            if (patch != null) {
                                TextButton(
                                    onClick = { onStartDownload(false) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.updates_download_full_instead,
                                            ArabicFormatters.formatBytes(fullSize)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverMist
                                    )
                                }
                            }
                        }
                    }
                }

                is UpdateUiState.Downloading -> {
                    val fraction = if (uiState.totalBytes > 0L) {
                        (uiState.downloadedBytes.toFloat() / uiState.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else {
                        -1f
                    }
                    GoldenSpotlightCard(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = if (uiState.isDelta) {
                                    stringResource(R.string.updates_downloading_delta, uiState.manifest.versionName)
                                } else {
                                    stringResource(R.string.updates_downloading_full, uiState.manifest.versionName)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneShimmer
                            )
                            if (fraction >= 0f) {
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = BurnishedGold,
                                    trackColor = CharcoalStage
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    LtrContent {
                                        Text(
                                            text = "${ArabicFormatters.formatBytes(uiState.downloadedBytes)} / ${ArabicFormatters.formatBytes(uiState.totalBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SilverMist
                                        )
                                    }
                                    LtrContent {
                                        Text(
                                            text = "${(fraction * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BurnishedGold
                                        )
                                    }
                                }
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = BurnishedGold,
                                    trackColor = CharcoalStage
                                )
                            }
                            TextButton(
                                onClick = onCancelOperation,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(text = stringResource(R.string.action_cancel), color = CrimsonDrama)
                            }
                        }
                    }
                }

                is UpdateUiState.Verifying -> {
                    GoldenSpotlightCard(highlighted = true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = BurnishedGold,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = stringResource(R.string.updates_verifying),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneShimmer
                            )
                        }
                    }
                }

                is UpdateUiState.Patching -> {
                    GoldenSpotlightCard(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.updates_patching_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneShimmer
                            )
                            LinearProgressIndicator(
                                progress = { uiState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = EmeraldStage,
                                trackColor = CharcoalStage
                            )
                            Text(
                                text = stringResource(R.string.updates_patching_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist
                            )
                        }
                    }
                }

                is UpdateUiState.ReadyToInstall -> {
                    val prepared = uiState.prepared
                    GoldenSpotlightCard(highlighted = true) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldStage,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.updates_ready_title, prepared.versionName),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText
                                    )
                                    Text(
                                        text = if (prepared.usedDeltaPatch) {
                                            stringResource(R.string.updates_ready_delta_body)
                                        } else {
                                            stringResource(R.string.updates_ready_full_body)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverMist
                                    )
                                }
                            }

                            if (!canInstall) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = CharcoalStage,
                                    border = BorderStroke(1.dp, GoldHairline)
                                ) {
                                    Text(
                                        text = stringResource(R.string.updates_install_permission_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChampagneShimmer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            if (uiState.isInstalling && uiState.pendingConfirmIntent == null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = BurnishedGold,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.updates_installing_session),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChampagneShimmer
                                    )
                                }
                            }

                            if (!uiState.installError.isNullOrBlank()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = DeepCrimson,
                                    border = BorderStroke(1.dp, CrimsonDrama)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = CrimsonDrama,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.updates_install_failed_title),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = IvoryText
                                            )
                                        }
                                        Text(
                                            text = uiState.installError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IvoryText
                                        )
                                        val detail = uiState.installErrorDetail
                                        if (!detail.isNullOrBlank()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(ObsidianVoid.copy(alpha = 0.55f))
                                                    .clickable {
                                                        clipboard.setText(AnnotatedString(detail))
                                                        onShowMessage(copiedMsg)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(modifier = Modifier.weight(1f)) {
                                                    LtrContent {
                                                        Text(
                                                            text = detail,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = SilverMist
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = stringResource(R.string.updates_copy_error),
                                                    tint = SilverMist,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            GoldPrimaryButton(
                                text = when {
                                    !canInstall -> stringResource(R.string.updates_allow_install)
                                    uiState.pendingConfirmIntent != null -> stringResource(R.string.updates_install_confirm_again)
                                    uiState.isInstalling -> stringResource(R.string.updates_installing_session)
                                    else -> stringResource(R.string.updates_install_now)
                                },
                                enabled = !uiState.isInstalling || uiState.pendingConfirmIntent != null || !canInstall,
                                onClick = startPrimaryInstall,
                                icon = if (canInstall) Icons.Rounded.InstallMobile else Icons.Rounded.Settings,
                                modifier = Modifier.testTag("updates_install_btn")
                            )

                            if (canInstall) {
                                TextButton(
                                    onClick = { launchFallbackInstaller(prepared.apkFile) },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text(
                                        text = stringResource(R.string.updates_install_fallback),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SilverMist
                                    )
                                }
                            }
                        }
                    }
                }

                is UpdateUiState.AuthRequired -> {
                    GoldenSpotlightCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.updates_private_repo_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneShimmer
                                )
                            }
                            Text(
                                text = stringResource(R.string.updates_private_repo_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverMist
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { sourceExpanded = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, GoldHairline)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = BurnishedGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.updates_configure_source),
                                        color = ChampagneShimmer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openUrl(uiState.releasesPageUrl) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SoftHairline)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInBrowser,
                                        contentDescription = null,
                                        tint = IvoryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.updates_open_browser),
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            TextButton(
                                onClick = onCheckForUpdates,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.updates_recheck),
                                    color = ChampagneShimmer
                                )
                            }
                        }
                    }
                }

                is UpdateUiState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = DeepCrimson,
                        border = BorderStroke(1.dp, CrimsonDrama)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = CrimsonDrama,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(R.string.updates_error_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryText
                                )
                            }
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCheckForUpdates,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, IvoryText.copy(alpha = 0.4f))
                                ) {
                                    Text(text = stringResource(R.string.updates_retry), color = IvoryText)
                                }
                                OutlinedButton(
                                    onClick = { openUrl(uiState.releasesPageUrl) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, IvoryText.copy(alpha = 0.3f))
                                ) {
                                    Text(
                                        text = stringResource(R.string.updates_open_browser),
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible Source Settings Card (repo slug + optional private token + cache cleanup)
            GoldenSpotlightCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { sourceExpanded = !sourceExpanded }
                        .testTag("updates_source_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.updates_source_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneShimmer
                            )
                            LtrContent {
                                Text(
                                    text = configuredRepo,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedAsh
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (sourceExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = SilverMist
                    )
                }

                AnimatedVisibility(visible = sourceExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = repoDraft,
                            onValueChange = { repoDraft = it },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("updates_repo_input"),
                            label = { Text(stringResource(R.string.updates_repo_label)) },
                            placeholder = { Text("owner/repo", color = MutedAsh) },
                            shape = RoundedCornerShape(14.dp),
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

                        OutlinedTextField(
                            value = tokenDraft,
                            onValueChange = { tokenDraft = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            label = {
                                Text(
                                    if (hasAccessToken) {
                                        stringResource(R.string.updates_token_saved_label)
                                    } else {
                                        stringResource(R.string.updates_token_label)
                                    }
                                )
                            },
                            supportingText = {
                                Text(
                                    text = stringResource(R.string.updates_token_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedAsh
                                )
                            },
                            visualTransformation = if (showToken) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showToken = !showToken }) {
                                    Icon(
                                        imageVector = if (showToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = SilverMist,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveSource(repoDraft, tokenDraft.takeIf { it.isNotBlank() })
                                    tokenDraft = ""
                                    sourceExpanded = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("updates_save_source_btn"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BurnishedGold)
                            ) {
                                Text(
                                    text = stringResource(R.string.updates_save_and_check),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChampagneShimmer
                                )
                            }
                            if (hasAccessToken) {
                                TextButton(
                                    onClick = onClearToken,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.updates_clear_token),
                                        color = CrimsonDrama
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = SoftHairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.updates_cache_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryText
                                )
                                LtrContent {
                                    Text(
                                        text = ArabicFormatters.formatBytes(cachedBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedAsh
                                    )
                                }
                            }
                            TextButton(
                                enabled = cachedBytes > 0L,
                                onClick = onClearCache
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CleaningServices,
                                    contentDescription = null,
                                    tint = if (cachedBytes > 0L) BurnishedGold else MutedAsh,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.updates_clear_cache),
                                    color = if (cachedBytes > 0L) ChampagneShimmer else MutedAsh
                                )
                            }
                        }
                    }
                }
            }

            // Concise explainer on how delta updates & unified signing work
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MidnightSlate.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, SoftHairline)
            ) {
                Text(
                    text = stringResource(R.string.updates_how_it_works),
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverMist,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
