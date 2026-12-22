package com.smartsave.contacts.ui.history

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.smartsave.contacts.numberengine.PhoneDisplay
import com.smartsave.contacts.R
import com.smartsave.contacts.domain.model.CandidateStatus
import com.smartsave.contacts.domain.model.ContactCandidate
import com.smartsave.contacts.ui.components.Chip
import com.smartsave.contacts.ui.components.EmptyState
import com.smartsave.contacts.ui.components.GradientHeader
import com.smartsave.contacts.ui.components.IconBadge
import com.smartsave.contacts.ui.review.sourceLabel
import com.smartsave.contacts.ui.theme.SmartTheme
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsState()
    val total by viewModel.total.collectAsState()
    val status by viewModel.status.collectAsState()
    val query by viewModel.query.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var confirmDelete by remember { mutableStateOf<ContactCandidate?>(null) }
    val restoredText = stringResource(R.string.history_restored_notice)
    val deletedText = stringResource(R.string.history_deleted_notice)
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GradientHeader(
                title = stringResource(R.string.history_title),
                subtitle = stringResource(R.string.history_subtitle, total),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (total == 0) {
                EmptyState(
                    icon = Icons.Filled.History,
                    title = stringResource(R.string.history_empty_title),
                    message = stringResource(R.string.history_empty_desc),
                    modifier = Modifier.padding(top = 24.dp),
                )
                return@Column
            }
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.review_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.review_clear_search_cd))
                        }
                    }
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = status == null,
                    onClick = { viewModel.setStatus(null) },
                    label = { Text(stringResource(R.string.history_filter_all)) },
                )
                listOf(CandidateStatus.SAVED, CandidateStatus.EXPORTED, CandidateStatus.DISMISSED).forEach { s ->
                    FilterChip(
                        selected = status == s,
                        onClick = { viewModel.setStatus(if (status == s) null else s) },
                        label = { Text(statusLabel(s)) },
                    )
                }
            }
            if (items.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = stringResource(R.string.review_empty_filtered_title),
                    message = stringResource(R.string.review_empty_filtered_desc),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items, key = { it.id }) { c ->
                        HistoryRow(
                            candidate = c,
                            dateText = dateFormat.format(Date(c.capturedAt)),
                            onRestore = {
                                viewModel.restore(c.id)
                                scope.launch { snackbar.showSnackbar(restoredText) }
                            },
                            onDelete = { confirmDelete = c },
                            onChat = {
                                val digits = c.e164.filter { it.isDigit() }
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))) }
                            },
                        )
                    }
                    item { Box(Modifier.navigationBarsPadding()) }
                }
            }
        }
    }

    confirmDelete?.let { c ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            icon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(c.suggestedName ?: PhoneDisplay.pretty(c.e164), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.history_delete_text))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(c.id)
                    confirmDelete = null
                    scope.launch { snackbar.showSnackbar(deletedText) }
                }) { Text(stringResource(R.string.history_delete_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.common_cancel)) } },
        )
    }
}

@Composable
private fun statusLabel(s: CandidateStatus): String =
    when (s) {
        CandidateStatus.SAVED -> stringResource(R.string.history_status_saved)
        CandidateStatus.EXPORTED -> stringResource(R.string.history_status_exported)
        CandidateStatus.DISMISSED -> stringResource(R.string.history_status_dismissed)
        CandidateStatus.PENDING -> stringResource(R.string.match_new)
    }

@Composable
private fun HistoryRow(
    candidate: ContactCandidate,
    dateText: String,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onChat: () -> Unit,
) {
    val brand = SmartTheme.brand
    var menu by remember { mutableStateOf(false) }
    val title = candidate.suggestedName ?: PhoneDisplay.pretty(candidate.e164)
    val (container, content) =
        when (candidate.status) {
            CandidateStatus.SAVED -> brand.successContainer to brand.success
            CandidateStatus.EXPORTED -> brand.infoContainer to brand.info
            else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(icon = Icons.Filled.History, containerColor = container, contentColor = content, size = 40)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (candidate.suggestedName != null) {
                    Text(PhoneDisplay.pretty(candidate.e164), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip(statusLabel(candidate.status), container = container, content = content)
                    Text(
                        "${sourceLabel(candidate.source)} · $dateText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onChat) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = stringResource(R.string.review_open_chat), tint = brand.success)
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.history_row_actions_cd, title))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.history_restore)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null) },
                        onClick = {
                            menu = false
                            onRestore()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.history_delete), color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menu = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}
