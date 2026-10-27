package com.fileflow.app.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fileflow.app.ui.util.LocalUserSettings
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fileflow.app.R
import com.fileflow.app.core.model.FileCategory
import com.fileflow.app.core.util.Formatters
import com.fileflow.app.core.util.MimeTypes
import com.fileflow.app.core.util.Paths
import com.fileflow.app.data.repo.ContentHit
import com.fileflow.app.domain.toFileItem
import com.fileflow.app.ui.components.InlineAction
import com.fileflow.app.ui.components.BulkHandlers
import com.fileflow.app.ui.components.BulkMoreSheet
import com.fileflow.app.ui.components.ConfirmDialog
import com.fileflow.app.ui.components.EmptyState
import com.fileflow.app.ui.components.FileActionSheet
import com.fileflow.app.ui.components.FileRow
import com.fileflow.app.ui.components.FilterTab
import com.fileflow.app.ui.components.FolderPickerSheet
import com.fileflow.app.ui.components.SearchField
import com.fileflow.app.ui.components.SelectionActionBar
import com.fileflow.app.ui.components.bulkBarActions
import com.fileflow.app.ui.util.FileIntents
import com.fileflow.app.ui.util.showMessage
import com.fileflow.app.core.model.FileItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    initialPath: String?,
    onCreateRule: (String) -> Unit,
    onConvert: (List<String>) -> Unit,
    onBatchRename: (List<String>) -> Unit,
    onCompress: (List<String>) -> Unit,
    onOpenFolder: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val deviceRoot by viewModel.deviceRoot.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val settings = LocalUserSettings.current
    val trashDays = settings.trashRetentionDays

    var showDelete by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var copyToFolder by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    var actionTarget by remember { mutableStateOf<FileItem?>(null) }

    LaunchedEffect(initialPath) {
        if (!initialPath.isNullOrBlank()) viewModel.setRoot(initialPath)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbar.showMessage(context, message) { group -> viewModel.undo(group) }
        }
    }

    // Back unwinds the screen before it leaves it: a selection first, then the
    // screen itself.
    BackHandler(enabled = state.selectionMode) { viewModel.clearSelection() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (state.selectionMode) {
                val handlers = BulkHandlers(
                    onShare = {
                        FileIntents.share(context, viewModel.toFileItems(state.selected))
                        viewModel.clearSelection()
                    },
                    onMove = { showPicker = true },
                    onCopy = {
                        showMore = false
                        copyToFolder = true
                    },
                    onConvert = { onConvert(state.selection.toList()) },
                    onBatchRename = { onBatchRename(state.selection.toList()) },
                    onCompress = { onCompress(state.selection.toList()) },
                    onCleanMetadata = {
                        showMore = false
                        viewModel.cleanMetadata()
                    },
                    onStar = {
                        showMore = false
                        viewModel.starSelection()
                    },
                    onDelete = {
                        if (settings.confirmDelete) showDelete = true
                        else viewModel.deleteSelected(permanent = !settings.useTrash)
                    },
                    onMore = { showMore = true },
                    transferFolder = settings.transferFolder,
                    onMoveToTransfer = if (settings.transferFolder.isNotBlank()) {
                        { viewModel.moveSelectedTo(settings.transferFolder) }
                    } else {
                        null
                    },
                    onSelectAll = viewModel::selectAll,
                    onDeselectAll = viewModel::clearSelection,
                )
                SelectionActionBar(
                    title = pluralStringResource(
                        R.plurals.item_count,
                        state.selection.size,
                        state.selection.size,
                    ),
                    subtitle = Formatters.bytes(state.selectedBytes),
                    actions = bulkBarActions(handlers),
                )
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { showSort = true }) {
                            Icon(Icons.Filled.Sort, contentDescription = stringResource(R.string.cd_sort))
                        }
                        DropdownMenu(expanded = showSort, onDismissRequest = { showSort = false }) {
                            SearchSort.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(labelForSort(option)) },
                                    onClick = {
                                        viewModel.setSort(option)
                                        showSort = false
                                    },
                                )
                            }
                        }
                    }
                    if (state.searching) {
                        IconButton(onClick = viewModel::stopSearch) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchField(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        placeholder = stringResource(R.string.search_hint),
                        trailing = {
                            if (state.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setQuery("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                                }
                            }
                        },
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SearchMode.entries.forEach { mode ->
                            FilterTab(
                                label = labelForMode(mode),
                                selected = state.mode == mode,
                                onClick = { viewModel.setMode(mode) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Where this search is looking. Without it, a search
                        // opened from inside a folder is silently scoped there
                        // and its empty result set reads as "the file is gone".
                        if (state.rootPath.isNotBlank() && state.mode == SearchMode.NAME) {
                            InputChip(
                                selected = true,
                                onClick = { viewModel.clearRoot() },
                                label = {
                                    Text(
                                        text = Paths.display(state.rootPath),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.width(16.dp),
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.search_scope_all),
                                        modifier = Modifier.width(16.dp),
                                    )
                                },
                            )
                        } else if (state.mode == SearchMode.NAME) {
                            AssistChip(
                                onClick = { },
                                enabled = false,
                                label = { Text(stringResource(R.string.search_whole_device)) },
                            )
                        }
                        if (state.mode == SearchMode.NAME) {
                            AssistChip(
                                onClick = { viewModel.toggleDeep() },
                                label = {
                                    Text(
                                        if (state.deep) stringResource(R.string.search_deep)
                                        else stringResource(R.string.search_any)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.FolderOpen,
                                        contentDescription = null,
                                        modifier = Modifier.width(16.dp),
                                    )
                                },
                            )
                            AssistChip(
                                onClick = { onCreateRule(state.query) },
                                label = { Text(stringResource(R.string.search_save_as_rule)) },
                            )
                        } else {
                            AssistChip(
                                onClick = viewModel::buildContentIndex,
                                label = {
                                    Text(
                                        if (state.contentIndexing) {
                                            state.contentProgress ?: stringResource(R.string.search_indexing)
                                        } else {
                                            stringResource(R.string.search_index_documents, state.contentIndexed)
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Description,
                                        contentDescription = null,
                                        modifier = Modifier.width(16.dp),
                                    )
                                },
                            )
                        }
                    }

                    if (state.mode == SearchMode.NAME) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            FileCategory.entries.forEach { category ->
                                FilterTab(
                                    label = labelForCategory(category),
                                    selected = category in state.filters.categories,
                                    onClick = { viewModel.toggleCategory(category) },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (state.searching) {
                                if (state.indexed) {
                                    stringResource(R.string.search_scanning, state.results.size)
                                } else {
                                    stringResource(R.string.search_live_scan)
                                }
                            } else {
                                pluralStringResource(
                                    R.plurals.result_count,
                                    state.results.size,
                                    state.results.size,
                                )
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // Answering from a stale index is the one case where a
                        // correct-looking result set can be wrong, so its age is
                        // shown and the fix is one tap away.
                        val stale = state.indexed && state.indexAge != null &&
                            System.currentTimeMillis() - (state.indexAge ?: 0L) > STALE_AFTER_MS
                        if (stale) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(
                                        R.string.search_index_stale,
                                        Formatters.relative(state.indexAge ?: 0L),
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                Spacer(Modifier.width(8.dp))
                                InlineAction(
                                    text = stringResource(R.string.search_rescan),
                                    onClick = viewModel::reindex,
                                    enabled = !state.reindexing,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }

                    if (state.selectionMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.browser_selected_count,
                                    state.selection.size,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = Formatters.bytes(state.selectedBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            // The verbs live in the bottom bar, like every
                            // other list: select-all, the count and a way out
                            // are all this row needs to hold.
                            IconButton(onClick = viewModel::selectAll) {
                                Icon(Icons.Filled.SelectAll, contentDescription = stringResource(R.string.cd_select_all))
                            }
                            IconButton(onClick = viewModel::clearSelection) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close))
                            }
                        }
                    }
                }

                if (state.mode != SearchMode.NAME) {
                    if (state.hits.isEmpty() && !state.searching) {
                        EmptyState(
                            icon = Icons.Filled.Description,
                            title = if (state.contentIndexed == 0) {
                                stringResource(R.string.search_no_index)
                            } else {
                                stringResource(R.string.search_empty)
                            },
                            body = if (state.contentIndexed == 0) {
                                stringResource(R.string.search_no_index_hint)
                            } else {
                                stringResource(R.string.search_empty_hint)
                            },
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            items(state.hits, key = { it.path }) { hit ->
                                ContentHitRow(
                                    hit = hit,
                                    onClick = {
                                        val extension = hit.name.substringAfterLast('.', "")
                                        FileIntents.open(
                                            context,
                                            FileItem(
                                                path = hit.path,
                                                name = hit.name,
                                                isDirectory = false,
                                                sizeBytes = 0L,
                                                lastModified = 0L,
                                                extension = extension,
                                                mimeType = MimeTypes.mimeFor(extension),
                                                category = MimeTypes.categoryOf(extension),
                                                isHidden = false,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                } else if (state.results.isEmpty() && !state.searching) {
                    EmptyState(
                        icon = Icons.Filled.Search,
                        title = stringResource(R.string.search_empty),
                        body = stringResource(R.string.search_empty_hint),
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        items(state.results, key = { it.path }) { candidate ->
                            // Converting allocates; doing it per frame for every
                            // visible row is pure garbage churn.
                            val item = remember(candidate.path) { candidate.toFileItem() }
                            FileRow(
                                modifier = Modifier.animateItem(),
                                item = item,
                                selectionMode = state.selectionMode,
                                selected = candidate.path in state.selection,
                                subtitle = "${Formatters.bytes(candidate.sizeBytes)} · ${
                                    Formatters.relative(candidate.lastModified)
                                } · ${Paths.display(candidate.path.substringBeforeLast('/'))}",
                                onClick = {
                                    if (state.selectionMode) {
                                        viewModel.toggleSelection(candidate.path)
                                    } else if (candidate.isDirectory) {
                                        onOpenFolder(candidate.path)
                                    } else {
                                        FileIntents.open(context, item)
                                    }
                                },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleSelection(candidate.path)
                                },
                                trailing = {
                                    IconButton(onClick = { actionTarget = item }) {
                                        Icon(
                                            Icons.Filled.MoreVert,
                                            contentDescription = stringResource(R.string.cd_more),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // Progress is rendered by the root-level operation bar: it stays
            // visible when the user navigates away, which a panel owned by this
            // screen could not.
        }
    }

    actionTarget?.let { item ->
        FileActionSheet(
            item = item,
            onDismiss = { actionTarget = null },
            onOpen = {
                FileIntents.open(context, item)
                actionTarget = null
            },
            onOpenWith = {
                FileIntents.openWith(context, item)
                actionTarget = null
            },
            onShowInFolder = {
                onOpenFolder(item.path.substringBeforeLast('/'))
                actionTarget = null
            },
            onShare = {
                FileIntents.share(context, listOf(item))
                actionTarget = null
            },
            onSelect = {
                viewModel.toggleSelection(item.path)
                actionTarget = null
            },
            onDelete = {
                // Deleting from the long-press menu acted on whatever happened
                // to be selected — and never asked. With the trash off that
                // permanently removes a set of files the user never picked.
                if (state.selection.size != 1 || !state.selection.contains(item.path)) {
                    viewModel.clearSelection()
                    viewModel.toggleSelection(item.path)
                }
                if (settings.confirmDelete) {
                    showDelete = true
                } else {
                    viewModel.deleteSelected(permanent = !settings.useTrash)
                }
                actionTarget = null
            },
        )
    }

    if (showDelete) {
        ConfirmDialog(
            title = pluralStringResource(R.plurals.delete_title, state.selection.size, state.selection.size),
            body = stringResource(R.string.delete_body, trashDays),
            confirmLabel = stringResource(R.string.delete_move_to_trash),
            onConfirm = {
                viewModel.deleteSelected(permanent = !settings.useTrash)
                showDelete = false
            },
            onDismiss = { showDelete = false },
            destructive = true,
        )
    }

    if (showPicker || copyToFolder) {
        val copying = copyToFolder
        FolderPickerSheet(
            startPath = state.rootPath.ifBlank { deviceRoot },
            title = stringResource(
                if (copying) R.string.action_copy_here else R.string.action_move_here
            ),
            onDismiss = {
                showPicker = false
                copyToFolder = false
            },
            onPick = { destination ->
                if (copying) viewModel.copySelectedTo(destination)
                else viewModel.moveSelectedTo(destination)
                showPicker = false
                copyToFolder = false
            },
        )
    }

    if (showMore) {
        BulkMoreSheet(
            items = viewModel.toFileItems(state.selected),
            bytes = state.selectedBytes,
            handlers = BulkHandlers(
                onShare = {
                    FileIntents.share(context, viewModel.toFileItems(state.selected))
                    showMore = false
                    viewModel.clearSelection()
                },
                onMove = {
                    showMore = false
                    showPicker = true
                },
                onCopy = {
                    showMore = false
                    copyToFolder = true
                },
                onConvert = {
                    showMore = false
                    onConvert(state.selection.toList())
                },
                onBatchRename = {
                    showMore = false
                    onBatchRename(state.selection.toList())
                },
                onCompress = {
                    showMore = false
                    onCompress(state.selection.toList())
                },
                onCleanMetadata = {
                    showMore = false
                    viewModel.cleanMetadata()
                },
                onStar = {
                    showMore = false
                    viewModel.starSelection()
                },
                onDelete = {
                    showMore = false
                    if (settings.confirmDelete) showDelete = true
                    else viewModel.deleteSelected(permanent = !settings.useTrash)
                },
                onMore = { showMore = false },
                transferFolder = settings.transferFolder,
                onMoveToTransfer = if (settings.transferFolder.isNotBlank()) {
                    {
                        showMore = false
                        viewModel.moveSelectedTo(settings.transferFolder)
                    }
                } else {
                    null
                },
                onSelectAll = viewModel::selectAll,
                onDeselectAll = viewModel::clearSelection,
            ),
            onDismiss = { showMore = false },
        )
    }
}

@Composable
private fun labelForMode(mode: SearchMode): String = when (mode) {
    SearchMode.NAME -> stringResource(R.string.search_mode_name)
    SearchMode.CONTENT -> stringResource(R.string.search_mode_content)
    SearchMode.SIMILAR -> stringResource(R.string.search_mode_similar)
}

/**
 * A document that matched inside, with the words around the hit. The snippet is
 * the whole point: a result that says only which file matched makes the user
 * open it to find out why.
 */
@Composable
private fun ContentHitRow(
    hit: ContentHit,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = hit.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (hit.fromVector) {
                Text(
                    text = stringResource(R.string.search_similar_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
        Text(
            text = hit.snippet,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = Paths.display(hit.path.substringBeforeLast('/')),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun labelForCategory(category: FileCategory): String = when (category) {
    FileCategory.IMAGES -> stringResource(R.string.cat_images)
    FileCategory.VIDEOS -> stringResource(R.string.cat_videos)
    FileCategory.AUDIO -> stringResource(R.string.cat_audio)
    FileCategory.DOCUMENTS -> stringResource(R.string.cat_documents)
    FileCategory.ARCHIVES -> stringResource(R.string.cat_archives)
    FileCategory.APPS -> stringResource(R.string.cat_apk)
    FileCategory.CODE -> stringResource(R.string.cat_code)
    FileCategory.OTHER -> stringResource(R.string.cat_other)
}

@Composable
private fun labelForSort(sort: SearchSort): String = when (sort) {
    SearchSort.RELEVANCE -> stringResource(R.string.search_sort_relevance)
    SearchSort.NAME -> stringResource(R.string.browser_sort_name)
    SearchSort.SIZE -> stringResource(R.string.browser_sort_size)
    SearchSort.NEWEST -> stringResource(R.string.browser_sort_date)
}

/**
 * Older than this and the index age is shown. Matches the freshness window the
 * app itself uses to decide whether a background refresh is owed, so the notice
 * never appears on an index the app still considers good enough to trust.
 */
private val STALE_AFTER_MS = com.fileflow.app.data.repo.FileIndexRepository.FRESH_FOR