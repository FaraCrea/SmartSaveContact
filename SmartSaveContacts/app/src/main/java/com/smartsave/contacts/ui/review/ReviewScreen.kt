package com.smartsave.contacts.ui.review

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.model.CaptureSource
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.domain.model.MatchStatus
import com.smartsave.contacts.domain.tagging.CandidateTag
import com.smartsave.contacts.util.ShareFileHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    onBack: () -> Unit,
    viewModel: ReviewViewModel = hiltViewModel(),
) {
    val candidates by viewModel.pendingCandidates.collectAsState()
    val totalPending by viewModel.totalPending.collectAsState()
    val selectedIds by viewModel.selectedIds.collectAsState()
    val saveSummary by viewModel.saveSummary.collectAsState()
    val undoIds by viewModel.undoDismissIds.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHost = remember { SnackbarHostState() }
    var showResetConfirm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ContactCandidate?>(null) }

    val writeContactsPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) viewModel.saveSelectedDirectlyToContacts()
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

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                },
                title = {
                    Text(
                        if (candidates.size == totalPending) {
                            stringResource(R.string.review_title, totalPending)
                        } else {
                            stringResource(R.string.review_title_filtered, candidates.size, totalPending)
                        },
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = { q -> viewModel.updateFilter { it.copy(query = q) } },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.review_search_hint)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            ) {
                FilterChip(
                    selected = filter.hideDuplicates,
                    onClick = { viewModel.updateFilter { it.copy(hideDuplicates = !it.hideDuplicates) } },
                    label = { Text(stringResource(R.string.review_filter_hide_dupes)) },
                    modifier = Modifier.padding(end = 6.dp),
                )
                SortChip(ReviewSort.NEWEST, R.string.review_sort_newest, filter, viewModel)
                SortChip(ReviewSort.CONFIDENCE, R.string.review_sort_confidence, filter, viewModel)
                SortChip(ReviewSort.TAG, R.string.review_sort_tag, filter, viewModel)
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            ) {
                FilterChip(
                    selected = filter.tag == null,
                    onClick = { viewModel.updateFilter { it.copy(tag = null) } },
                    label = { Text(stringResource(R.string.review_filter_all_tags)) },
                    modifier = Modifier.padding(end = 6.dp),
                )
                listOf(CandidateTag.LEAD, CandidateTag.CUSTOMER, CandidateTag.PERSONAL).forEach { t ->
                    FilterChip(
                        selected = filter.tag == t,
                        onClick = { viewModel.updateFilter { it.copy(tag = if (it.tag == t) null else t) } },
                        label = { Text(tagLabel(t)) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                Button(onClick = { viewModel.selectAll() }) { Text(stringResource(R.string.review_btn_select_all)) }
                if (selectedIds.isNotEmpty()) {
                    OutlinedButton(
                        modifier = Modifier.padding(start = 8.dp),
                        onClick = { viewModel.clearSelection() },
                    ) { Text(stringResource(R.string.review_btn_clear_selection)) }
                    Text(
                        stringResource(R.string.review_selected_count, selectedIds.size),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            if (candidates.isEmpty()) {
                Text(stringResource(R.string.review_empty), modifier = Modifier.padding(16.dp).weight(1f))
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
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
                                    context.startActivity(
                                        android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://wa.me/$digits"),
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }
            }

            androidx.compose.material3.Surface(
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = selectedIds.isNotEmpty(),
                        onClick = {
                            val hasPermission =
                                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) ==
                                    PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                viewModel.saveSelectedDirectlyToContacts()
                            } else {
                                writeContactsPermission.launch(Manifest.permission.WRITE_CONTACTS)
                            }
                        },
                    ) {
                        Text(stringResource(R.string.review_btn_save_direct))
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                val ids = selectedIds
                                scope.launch {
                                    val vcf = viewModel.buildVcfForSelected()
                                    val baseName = viewModel.getExportFileBaseName()
                                    ShareFileHelper.shareAsFile(context, vcf, "$baseName.vcf", "text/x-vcard")
                                    viewModel.markExported(ids)
                                }
                            },
                        ) { Text(stringResource(R.string.review_btn_export_vcf)) }

                        OutlinedButton(
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                val ids = selectedIds
                                scope.launch {
                                    val csv = viewModel.buildCsvForSelected()
                                    val baseName = viewModel.getExportFileBaseName()
                                    ShareFileHelper.shareAsFile(context, csv, "$baseName.csv", "text/csv")
                                    viewModel.markExported(ids)
                                }
                            },
                        ) { Text(stringResource(R.string.review_btn_export_csv)) }
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        TextButton(
                            modifier = Modifier.weight(1f),
                            enabled = selectedIds.isNotEmpty(),
                            onClick = { viewModel.dismissSelected() },
                        ) { Text(stringResource(R.string.review_btn_dismiss_selected)) }
                        TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.dismissExactDuplicates() },
                        ) { Text(stringResource(R.string.review_btn_dismiss_dupes)) }
                    }

                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { showResetConfirm = true },
                    ) { Text(stringResource(R.string.review_btn_reset_all), color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    editing?.let { candidate ->
        var name by remember(candidate.id) { mutableStateOf(candidate.suggestedName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.review_edit_name_title)) },
            text = {
                Column {
                    Text(candidate.e164)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.review_edit_name_hint)) },
                    )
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
            title = { Text(stringResource(R.string.review_reset_dialog_title)) },
            text = { Text(stringResource(R.string.review_reset_dialog_text)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAllCaptured()
                    showResetConfirm = false
                }) { Text(stringResource(R.string.review_reset_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(stringResource(R.string.common_cancel)) }
            },
        )
    }
}

@Composable
private fun SortChip(
    sort: ReviewSort,
    labelRes: Int,
    filter: ReviewFilter,
    viewModel: ReviewViewModel,
) {
    FilterChip(
        selected = filter.sort == sort,
        onClick = { viewModel.updateFilter { it.copy(sort = sort) } },
        label = { Text(stringResource(labelRes)) },
        modifier = Modifier.padding(end = 6.dp),
    )
}

@Composable
private fun CandidateRow(
    candidate: ContactCandidate,
    checked: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onChat: () -> Unit,
) {
    val isDuplicate = candidate.matchStatus != MatchStatus.NEW
    androidx.compose.material3.Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium,
        colors =
            androidx.compose.material3.CardDefaults.cardColors(
                containerColor =
                    if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f).clickable(onClick = onToggle).padding(vertical = 4.dp)) {
                Text(candidate.suggestedName ?: candidate.e164, style = MaterialTheme.typography.titleMedium)
                if (candidate.suggestedName != null) {
                    Text(candidate.e164, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    stringResource(
                        R.string.review_candidate_meta,
                        sourceLabel(candidate.source),
                        candidate.confidence,
                        matchLabel(candidate.matchStatus),
                        tagLabel(candidate.tag),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDuplicate) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onChat) {
                Icon(
                    Icons.AutoMirrored.Filled.Chat,
                    contentDescription = stringResource(R.string.review_open_chat),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun sourceLabel(source: CaptureSource): String =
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
private fun matchLabel(status: MatchStatus): String =
    when (status) {
        MatchStatus.NEW -> stringResource(R.string.match_new)
        MatchStatus.LIKELY_DUPLICATE -> stringResource(R.string.match_likely_duplicate)
        MatchStatus.EXACT_DUPLICATE -> stringResource(R.string.match_exact_duplicate)
    }

@Composable
private fun tagLabel(tag: CandidateTag): String =
    when (tag) {
        CandidateTag.LEAD -> stringResource(R.string.tag_lead)
        CandidateTag.CUSTOMER -> stringResource(R.string.tag_customer)
        CandidateTag.PERSONAL -> stringResource(R.string.tag_personal)
        CandidateTag.UNKNOWN -> ""
    }
