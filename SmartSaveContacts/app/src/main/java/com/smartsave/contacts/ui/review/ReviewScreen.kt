package com.smartsave.contacts.ui.review

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.tagging.CandidateTag
import com.smartsave.contacts.ui.components.BottomActionBar
import com.smartsave.contacts.ui.components.Chip
import com.smartsave.contacts.ui.components.EmptyState
import com.smartsave.contacts.ui.components.GradientHeader
import com.smartsave.contacts.ui.components.PrimaryButton
import com.smartsave.contacts.ui.components.SectionLabel
import com.smartsave.contacts.ui.components.SwitchRow
import com.smartsave.contacts.numberengine.PhoneDisplay
import com.smartsave.contacts.ui.theme.SmartTheme
import com.smartsave.contacts.util.ShareFileHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit = {},
    viewModel: ReviewViewModel = hiltViewModel(),
) {
    val candidates by viewModel.pendingCandidates.collectAsState()
    val totalPending by viewModel.totalPending.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val saveSummary by viewModel.saveSummary.collectAsState()
    val undoIds by viewModel.undoDismissIds.collectAsState()
    val exportedPrompt by viewModel.exportedPrompt.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHost = remember { SnackbarHostState() }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ContactCandidate?>(null) }
    val saving by viewModel.saving.collectAsState()
    val noDupes by viewModel.noDuplicatesNotice.collectAsState()
    var permissionDenied by remember { mutableStateOf(false) }

    val writeContactsPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.saveSelectedDirectlyToContacts(allIfNoneSelected = true) else permissionDenied = true
        }

    // Before, a denied permission did nothing at all; now the user is told why and where to fix it.
    val deniedText = stringResource(R.string.review_permission_denied)
    val openSettingsLabel = stringResource(R.string.review_open_settings)
    LaunchedEffect(permissionDenied) {
        if (permissionDenied) {
            permissionDenied = false
            val r = snackbarHost.showSnackbar(deniedText, actionLabel = openSettingsLabel, duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) {
                runCatching {
                    context.startActivity(
                        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }
            }
        }
    }

    val noDupesText = stringResource(R.string.review_no_dupes)
    LaunchedEffect(noDupes) {
        if (noDupes) {
            viewModel.consumeNoDuplicatesNotice()
            snackbarHost.showSnackbar(noDupesText)
        }
    }

    val summaryText = saveSummary?.let { stringResource(R.string.review_save_summary, it.saved, it.skippedDuplicates, it.failed) }
    LaunchedEffect(saveSummary) {
        if (summaryText != null) {
            snackbarHost.showSnackbar(summaryText, duration = SnackbarDuration.Long)
            viewModel.consumeSaveSummary()
        }
    }

    val dismissedText = stringResource(R.string.review_dismissed_notice, undoIds.size)
    val undoLabel = stringResource(R.string.review_undo)
    LaunchedEffect(undoIds) {
        if (undoIds.isNotEmpty()) {
            val result = snackbarHost.showSnackbar(dismissedText, actionLabel = undoLabel, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDismiss() else viewModel.consumeUndo()
        }
    }

    val exportedText = stringResource(R.string.review_exported_prompt, exportedPrompt.size)
    val markLabel = stringResource(R.string.review_exported_mark)
    LaunchedEffect(exportedPrompt) {
        if (exportedPrompt.isNotEmpty()) {
            val ids = exportedPrompt
            val result = snackbarHost.showSnackbar(exportedText, actionLabel = markLabel, duration = SnackbarDuration.Indefinite, withDismissAction = true)
            if (result == SnackbarResult.ActionPerformed) viewModel.markExported(ids) else viewModel.consumeExportedPrompt()
        }
    }

    fun export(vcf: Boolean) {
        val ids = viewModel.selectedForExport()
        if (ids.isEmpty()) return
        scope.launch {
            val body = if (vcf) viewModel.buildVcfForSelected() else viewModel.buildCsvForSelected()
            val baseName = viewModel.getExportFileBaseName()
            if (vcf) {
                ShareFileHelper.shareAsFile(context, body, "$baseName.vcf", "text/x-vcard")
            } else {
                ShareFileHelper.shareAsFile(context, body, "$baseName.csv", "text/csv")
            }
            viewModel.offerMarkExported(ids)
        }
    }

    val filtersActive = filter.hideDuplicates || filter.tag != null || filter.source != null
    val filterCount = listOf(filter.hideDuplicates, filter.tag != null, filter.source != null).count { it }
    val allVisibleSelected = candidates.isNotEmpty() && selectedIds.size == candidates.size

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GradientHeader(
                title = stringResource(R.string.review_header_title),
                subtitle =
                    if (candidates.size == totalPending) {
                        stringResource(R.string.review_header_subtitle, totalPending)
                    } else {
                        stringResource(R.string.review_header_subtitle_filtered, candidates.size, totalPending)
                    },
                onBack = onBack,
                actions = {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            colors =
                                IconButtonDefaults.iconButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = SmartTheme.brand.onHero,
                                ),
                        ) { Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.review_more_cd)) }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.review_menu_history)) },
                                leadingIcon = { Icon(Icons.Filled.History, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onOpenHistory()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.review_btn_dismiss_dupes)) },
                                leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    viewModel.dismissExactDuplicates()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.review_btn_reset_all), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                },
                                onClick = {
                                    showMenu = false
                                    showResetConfirm = true
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (totalPending > 0) {
                BottomActionBar {
                    PrimaryButton(
                        text =
                            when {
                                saving -> stringResource(R.string.review_saving)
                                // Nothing selected: one tap saves everything shown, no "select all" step needed.
                                selectedIds.isEmpty() -> stringResource(R.string.review_save_all_n, candidates.size)
                                else -> stringResource(R.string.review_save_n, selectedIds.size)
                            },
                        icon = Icons.Filled.PersonAdd,
                        enabled = !saving && candidates.isNotEmpty(),
                        loading = saving,
                        onClick = {
                            val hasPermission =
                                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) ==
                                    PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                viewModel.saveSelectedDirectlyToContacts(allIfNoneSelected = true)
                            } else {
                                writeContactsPermission.launch(Manifest.permission.WRITE_CONTACTS)
                            }
                        },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showExportMenu = true },
                                enabled = selectedIds.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                Icon(Icons.Filled.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.review_export))
                            }
                            DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(stringResource(R.string.review_btn_export_vcf))
                                            Text(
                                                stringResource(R.string.review_export_vcf_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    onClick = {
                                        showExportMenu = false
                                        export(vcf = true)
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(stringResource(R.string.review_btn_export_csv))
                                            Text(
                                                stringResource(R.string.review_export_csv_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    onClick = {
                                        showExportMenu = false
                                        export(vcf = false)
                                    },
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { viewModel.dismissSelected() },
                            enabled = selectedIds.isNotEmpty(),
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.review_dismiss_short))
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (totalPending == 0) {
                EmptyState(
                    icon = Icons.Filled.Inbox,
                    title = stringResource(R.string.review_empty_title),
                    message = stringResource(R.string.review_empty_desc),
                    actionLabel = stringResource(R.string.review_menu_history),
                    onAction = onOpenHistory,
                    modifier = Modifier.padding(top = 24.dp),
                )
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = filter.query,
                    onValueChange = { q -> viewModel.updateFilter { it.copy(query = q) } },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.review_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateFilter { it.copy(query = "") } }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.review_clear_search_cd))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f),
                )
                BadgedBox(badge = { if (filterCount > 0) Badge { Text(filterCount.toString()) } }) {
                    IconButton(
                        onClick = { showFilters = true },
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor =
                                    if (filtersActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor =
                                    if (filtersActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            ),
                        modifier = Modifier.size(52.dp),
                    ) { Icon(Icons.Filled.FilterList, contentDescription = stringResource(R.string.review_filter_btn)) }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { viewModel.toggleSelectAll() }, enabled = candidates.isNotEmpty()) {
                    Text(
                        if (allVisibleSelected) {
                            stringResource(R.string.review_unselect_all)
                        } else {
                            stringResource(R.string.review_select_all_count, candidates.size)
                        },
                    )
                }
                Spacer(Modifier.weight(1f))
                if (selectedIds.isNotEmpty()) {
                    Chip(
                        stringResource(R.string.review_selected_count, selectedIds.size),
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else if (filtersActive) {
                    TextButton(onClick = { viewModel.clearFilters() }) { Text(stringResource(R.string.review_filter_clear)) }
                } else {
                    Text(
                        stringResource(R.string.review_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
            }

            if (candidates.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = stringResource(R.string.review_empty_filtered_title),
                    message = stringResource(R.string.review_empty_filtered_desc),
                    actionLabel = stringResource(R.string.review_filter_clear),
                    onAction = {
                        viewModel.updateFilter { it.copy(query = "") }
                        viewModel.clearFilters()
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(candidates, key = { it.id }) { candidate ->
                        CandidateRow(
                            candidate = candidate,
                            checked = candidate.id in selectedIds,
                            onToggle = { viewModel.toggleSelected(candidate.id) },
                            onEdit = { editing = candidate },
                            onChat = {
                                // wa.me needs digits only (no plus sign).
                                val digits = candidate.e164.filter { it.isDigit() }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filter = filter,
            onChange = { t -> viewModel.updateFilter(t) },
            onClear = { viewModel.clearFilters() },
            onDismiss = { showFilters = false },
        )
    }

    editing?.let { candidate ->
        var name by remember(candidate.id) { mutableStateOf(candidate.suggestedName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = null },
            icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
            title = { Text(stringResource(R.string.review_edit_name_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(PhoneDisplay.pretty(candidate.e164), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.review_edit_name_hint)) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = {
                            viewModel.dismissOne(candidate.id)
                            editing = null
                        },
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.review_edit_dismiss))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(candidate.id, name)
                    editing = null
                }) { Text(stringResource(R.string.common_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            icon = { Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.review_reset_dialog_title)) },
            text = { Text(stringResource(R.string.review_reset_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAllCaptured()
                    showResetConfirm = false
                }) { Text(stringResource(R.string.review_reset_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    filter: ReviewFilter,
    onChange: ((ReviewFilter) -> ReviewFilter) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.review_filter_title), style = MaterialTheme.typography.titleLarge)

            SwitchRow(
                title = stringResource(R.string.review_filter_hide_dupes),
                subtitle = stringResource(R.string.review_filter_dupes_desc),
                checked = filter.hideDuplicates,
                onCheckedChange = { v -> onChange { it.copy(hideDuplicates = v) } },
            )

            SectionLabel(stringResource(R.string.review_filter_sort))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ReviewSort.NEWEST to R.string.review_sort_newest,
                    ReviewSort.CONFIDENCE to R.string.review_sort_confidence,
                    ReviewSort.TAG to R.string.review_sort_tag,
                ).forEach { (sort, label) ->
                    FilterChip(
                        selected = filter.sort == sort,
                        onClick = { onChange { it.copy(sort = sort) } },
                        label = { Text(stringResource(label)) },
                    )
                }
            }

            SectionLabel(stringResource(R.string.review_filter_tag))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.tag == null,
                    onClick = { onChange { it.copy(tag = null) } },
                    label = { Text(stringResource(R.string.review_filter_all_tags)) },
                )
                listOf(CandidateTag.LEAD, CandidateTag.CUSTOMER, CandidateTag.PERSONAL).forEach { t ->
                    FilterChip(
                        selected = filter.tag == t,
                        onClick = { onChange { it.copy(tag = if (it.tag == t) null else t) } },
                        label = { Text(tagLabel(t)) },
                    )
                }
            }

            SectionLabel(stringResource(R.string.review_filter_source))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.source == null,
                    onClick = { onChange { it.copy(source = null) } },
                    label = { Text(stringResource(R.string.review_filter_all_sources)) },
                )
                CaptureSource.entries.filter { it != CaptureSource.CHROME_EXTENSION }.forEach { s ->
                    FilterChip(
                        selected = filter.source == s,
                        onClick = { onChange { it.copy(source = if (it.source == s) null else s) } },
                        label = { Text(sourceLabel(s)) },
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f), shape = MaterialTheme.shapes.medium) {
                    Text(stringResource(R.string.review_filter_clear))
                }
                PrimaryButton(text = stringResource(R.string.review_filter_done), onClick = onDismiss, modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateRow(
    candidate: ContactCandidate,
    checked: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onChat: () -> Unit,
) {
    val brand = SmartTheme.brand
    val isDuplicate = candidate.matchStatus != MatchStatus.NEW
    val borderColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .border(if (checked) 2.dp else 1.dp, borderColor, MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color =
            if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(name = candidate.suggestedName, checked = checked)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    candidate.suggestedName ?: PhoneDisplay.pretty(candidate.e164),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (candidate.suggestedName != null) {
                    Text(
                        PhoneDisplay.pretty(candidate.e164),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Chip(sourceLabel(candidate.source))
                    Chip(stringResource(R.string.review_confidence_chip, candidate.confidence))
                    if (isDuplicate) {
                        Chip(matchLabel(candidate.matchStatus), container = brand.warningContainer, content = brand.warning)
                    } else {
                        Chip(matchLabel(candidate.matchStatus), container = brand.successContainer, content = brand.success)
                    }
                    if (candidate.tag != CandidateTag.UNKNOWN) {
                        Chip(tagLabel(candidate.tag), container = brand.infoContainer, content = brand.info)
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onChat) {
                    Icon(
                        Icons.AutoMirrored.Filled.Chat,
                        contentDescription = stringResource(R.string.review_open_chat),
                        tint = brand.success,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.review_edit_name_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Avatar(
    name: String?,
    checked: Boolean,
) {
    val initials =
        name
            ?.split(' ', '-', '_')
            ?.filter { it.isNotBlank() && it.first().isLetter() }
            ?.take(2)
            ?.joinToString("") { it.first().uppercase() }
            .orEmpty()
    Box(
        modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        when {
            checked ->
                Icon(
                    Icons.Filled.Check,
                    contentDescription = stringResource(R.string.review_selected_cd),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            initials.isNotEmpty() ->
                Text(initials, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            else ->
                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
internal fun sourceLabel(source: CaptureSource): String =
    when (source) {
        CaptureSource.MANUAL_PASTE -> stringResource(R.string.source_manual_paste)
        CaptureSource.SHARE_INTENT -> stringResource(R.string.source_share_intent)
        CaptureSource.OCR_IMAGE -> stringResource(R.string.source_ocr_image)
        CaptureSource.CALL_LOG -> stringResource(R.string.source_call_log)
        CaptureSource.NOTIFICATION -> stringResource(R.string.source_notification)
        CaptureSource.ACCESSIBILITY -> stringResource(R.string.source_accessibility)
        CaptureSource.CHROME_EXTENSION -> stringResource(R.string.source_chrome_extension)
    }

@Composable
internal fun matchLabel(status: MatchStatus): String =
    when (status) {
        MatchStatus.NEW -> stringResource(R.string.match_new)
        MatchStatus.LIKELY_DUPLICATE -> stringResource(R.string.match_likely_duplicate)
        MatchStatus.EXACT_DUPLICATE -> stringResource(R.string.match_exact_duplicate)
    }

@Composable
internal fun tagLabel(tag: CandidateTag): String =
    when (tag) {
        CandidateTag.LEAD -> stringResource(R.string.tag_lead)
        CandidateTag.CUSTOMER -> stringResource(R.string.tag_customer)
        CandidateTag.PERSONAL -> stringResource(R.string.tag_personal)
        CandidateTag.UNKNOWN -> ""
    }
