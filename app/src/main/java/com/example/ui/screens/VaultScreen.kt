package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FilterListOff
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FilmProjectEntity
import com.example.ui.components.CinematicFilterChip
import com.example.ui.components.GoldPrimaryButton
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
import com.example.ui.viewmodel.VaultProjectItem
import com.example.ui.viewmodel.VaultSortOrder
import com.example.util.ArabicFormatters
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultScreen(
    items: List<VaultProjectItem>,
    totalProjectsCount: Int,
    searchQuery: String,
    availableGenres: List<String>,
    selectedGenreFilter: String?,
    sortOrder: VaultSortOrder,
    contentPadding: PaddingValues,
    onSearchChange: (String) -> Unit,
    onGenreFilterSelect: (String?) -> Unit,
    onSortOrderSelect: (VaultSortOrder) -> Unit,
    onClearFilters: () -> Unit,
    onProjectClick: (Long) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onGoToStudio: () -> Unit
) {
    val layoutDirection = LocalLayoutDirection.current
    var pendingDelete by remember { mutableStateOf<FilmProjectEntity?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    val sortLabel = when (sortOrder) {
        VaultSortOrder.NEWEST -> stringResource(R.string.vault_sort_newest)
        VaultSortOrder.OLDEST -> stringResource(R.string.vault_sort_oldest)
        VaultSortOrder.TITLE_ASC -> stringResource(R.string.vault_sort_title)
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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with count + sort button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.vault_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = IvoryText
                    )
                    Text(
                        text = if (totalProjectsCount > 0) {
                            "${ArabicFormatters.formatProjectCount(totalProjectsCount)} • ${stringResource(R.string.vault_subtitle)}"
                        } else {
                            stringResource(R.string.vault_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SilverMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (totalProjectsCount > 1) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showSortMenu = true }
                                .testTag("vault_sort_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = MidnightSlate,
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sort,
                                    contentDescription = stringResource(R.string.vault_sort_label),
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = sortLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChampagneShimmer,
                                    maxLines = 1
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = SmokedVelvet,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldHairline)
                        ) {
                            val options = listOf(
                                VaultSortOrder.NEWEST to stringResource(R.string.vault_sort_newest),
                                VaultSortOrder.OLDEST to stringResource(R.string.vault_sort_oldest),
                                VaultSortOrder.TITLE_ASC to stringResource(R.string.vault_sort_title)
                            )
                            options.forEach { (order, label) ->
                                val selected = order == sortOrder
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected) ChampagneShimmer else IvoryText
                                        )
                                    },
                                    trailingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = BurnishedGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        onSortOrderSelect(order)
                                        showSortMenu = false
                                    },
                                    modifier = Modifier.testTag("vault_sort_${order.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            if (totalProjectsCount > 0 || searchQuery.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.vault_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedAsh
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.testTag("vault_clear_search")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.vault_clear_search),
                                    tint = SilverMist,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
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
            }

            // Genre filter bar when multiple genres exist
            if (availableGenres.size > 1 || selectedGenreFilter != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CinematicFilterChip(
                        label = stringResource(R.string.vault_filter_all),
                        selected = selectedGenreFilter == null,
                        onClick = { onGenreFilterSelect(null) },
                        modifier = Modifier.testTag("vault_filter_all")
                    )
                    availableGenres.forEach { genre ->
                        CinematicFilterChip(
                            label = genre,
                            selected = selectedGenreFilter == genre,
                            onClick = {
                                onGenreFilterSelect(if (selectedGenreFilter == genre) null else genre)
                            },
                            modifier = Modifier.testTag("vault_filter_$genre")
                        )
                    }
                }
            }

            when {
                totalProjectsCount == 0 -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GoldenSpotlightCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_vault_1797474192672),
                                    contentDescription = stringResource(R.string.vault_empty_title),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Text(
                                    text = stringResource(R.string.vault_empty_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChampagneShimmer,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.vault_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverMist,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                GoldPrimaryButton(
                                    text = stringResource(R.string.vault_go_to_studio),
                                    onClick = onGoToStudio,
                                    icon = Icons.Rounded.AutoAwesome,
                                    modifier = Modifier.testTag("empty_vault_studio_cta")
                                )
                            }
                        }
                    }
                }

                items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GoldenSpotlightCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MidnightSlate),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SearchOff,
                                        contentDescription = null,
                                        tint = BurnishedGold,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.vault_no_results_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChampagneShimmer,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(R.string.vault_no_results_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SilverMist,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                GoldPrimaryButton(
                                    text = stringResource(R.string.vault_clear_filters),
                                    onClick = onClearFilters,
                                    icon = Icons.Rounded.FilterListOff,
                                    modifier = Modifier.testTag("vault_clear_filters_cta")
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(items, key = { it.project.id }) { item ->
                            VaultProjectCard(
                                item = item,
                                onClick = { onProjectClick(item.project.id) },
                                onDeleteClick = { pendingDelete = item.project },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = SmokedVelvet,
            titleContentColor = IvoryText,
            textContentColor = SilverMist,
            title = { Text(text = stringResource(R.string.vault_confirm_delete_title)) },
            text = {
                Text(text = stringResource(R.string.vault_confirm_delete_msg, target.title))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProject(target.id)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_project")
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = CrimsonDrama
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.testTag("cancel_delete_project")
                ) {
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
private fun VaultProjectCard(
    item: VaultProjectItem,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val project = item.project
    val dateFormatter = remember {
        SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("ar"))
    }
    val formattedDate = remember(project.updatedAt) {
        dateFormatter.format(Date(project.updatedAt))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("project_card_${project.id}"),
        shape = RoundedCornerShape(18.dp),
        color = SmokedVelvet,
        border = BorderStroke(1.dp, GoldHairline),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Optional visual cover thumbnail or subtle studio emblem
                if (!item.coverImagePath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(item.coverImagePath),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightSlate)
                    )
                } else {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MidnightSlate,
                        border = BorderStroke(1.dp, GoldHairline)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MovieFilter,
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = IvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ArabicFormatters.formatSceneCount(item.sceneCount)} • " +
                            "${ArabicFormatters.formatShotCount(item.shotCount)} • " +
                            ArabicFormatters.formatCharacterCount(item.characterCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedAsh,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_project_${project.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.vault_delete_project),
                        tint = SilverMist,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = project.logline,
                style = MaterialTheme.typography.bodyMedium,
                color = SilverMist,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CharcoalStage,
                        border = BorderStroke(1.dp, SoftHairline)
                    ) {
                        Text(
                            text = project.genre,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneShimmer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MidnightSlate,
                        border = BorderStroke(1.dp, GoldHairline)
                    ) {
                        LtrContent {
                            Text(
                                text = project.aspectRatio,
                                style = MaterialTheme.typography.labelSmall,
                                color = BurnishedGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (item.totalDurationSeconds > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MidnightSlate,
                            border = BorderStroke(1.dp, SoftHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = SilverMist,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = ArabicFormatters.formatDuration(item.totalDurationSeconds),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SilverMist
                                )
                            }
                        }
                    }
                }

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedAsh,
                    maxLines = 1
                )
            }
        }
    }
}
