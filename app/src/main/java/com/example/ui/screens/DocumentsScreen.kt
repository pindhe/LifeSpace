package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.DocumentEntity
import com.example.localization.LocalStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LifeSpaceCard
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    viewModel: LifeSpaceViewModel,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val documents by viewModel.documents.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var previewDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var renameDoc by remember { mutableStateOf<DocumentEntity?>(null) }
    var deleteDoc by remember { mutableStateOf<DocumentEntity?>(null) }

    val errorMap = remember(strings) {
        mapOf(
            "file_too_large" to strings.fileTooLargeError,
            "unsupported_file_type" to strings.unsupportedFileError,
            "file_read_failed" to strings.fileReadError
        )
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let {
                viewModel.importDocument(
                    uri = it,
                    folderName = selectedFolder ?: "Documents",
                    errorMessages = errorMap
                )
            }
        }
    )

    val folders = remember(documents) {
        (listOf("Documents", "Work", "Study", "Personal") + documents.map { it.folderName }).distinct()
    }

    val filteredDocs = remember(documents, searchQuery, selectedFolder) {
        documents.filter { doc ->
            val matchesQuery = searchQuery.isBlank() || doc.name.contains(searchQuery, ignoreCase = true)
            val matchesFolder = selectedFolder == null || doc.folderName == selectedFolder
            matchesQuery && matchesFolder
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.filesTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("documents_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { openDocLauncher.launch(arrayOf("*/*")) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                text = { Text(strings.uploadDocument) },
                modifier = Modifier.testTag("upload_document_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchDocuments) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("documents_search_input")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFolder == null,
                        onClick = { selectedFolder = null },
                        label = { Text(strings.all) }
                    )
                }
                items(folders) { folder ->
                    FilterChip(
                        selected = selectedFolder == folder,
                        onClick = { selectedFolder = if (selectedFolder == folder) null else folder },
                        label = { Text(folder) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            if (filteredDocs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Outlined.FolderOpen,
                        title = strings.emptyDocumentsTitle,
                        body = strings.emptyDocumentsBody,
                        actionLabel = strings.uploadDocument,
                        onAction = { openDocLauncher.launch(arrayOf("*/*")) },
                        testTag = "empty_documents_state"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filteredDocs, key = { it.id }) { doc ->
                        LifeSpaceCard(
                            onClick = { previewDoc = doc },
                            modifier = Modifier.testTag("document_card_${doc.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            doc.mimeType.startsWith("image/") -> Icons.Outlined.Image
                                            doc.mimeType.startsWith("audio/") -> Icons.Outlined.AudioFile
                                            doc.mimeType.contains("pdf") -> Icons.Outlined.PictureAsPdf
                                            else -> Icons.Outlined.InsertDriveFile
                                        },
                                        contentDescription = doc.name,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${doc.folderName} • ${formatBytes(doc.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.secondaryText
                                    )
                                }
                                IconButton(onClick = { renameDoc = doc }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = strings.rename, tint = ext.secondaryText)
                                }
                                IconButton(onClick = { deleteDoc = doc }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = ext.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewDoc?.let { doc ->
        val textContent = remember(doc.id) { viewModel.readDocumentTextPreview(doc) }
        AlertDialog(
            onDismissRequest = { previewDoc = null },
            title = { Text(doc.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (doc.mimeType.startsWith("image/")) {
                        AsyncImage(
                            model = File(doc.localPath),
                            contentDescription = doc.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else if (textContent != null) {
                        Text(textContent, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text(
                            text = "${doc.mimeType}\n${formatBytes(doc.sizeBytes)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.openDocumentExternally(doc)
                    previewDoc = null
                }) {
                    Text(strings.openExternally)
                }
            },
            dismissButton = {
                TextButton(onClick = { previewDoc = null }) { Text(strings.cancel) }
            }
        )
    }

    renameDoc?.let { doc ->
        var newName by remember { mutableStateOf(doc.name) }
        AlertDialog(
            onDismissRequest = { renameDoc = null },
            title = { Text(strings.rename) },
            text = {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameDocument(doc, newName)
                    renameDoc = null
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { renameDoc = null }) { Text(strings.cancel) }
            }
        )
    }

    deleteDoc?.let { doc ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMsg,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                viewModel.deleteDocument(doc)
                deleteDoc = null
            },
            onDismiss = { deleteDoc = null }
        )
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "%.1f KB".format(kb)
    return "%.1f MB".format(kb / 1024.0)
}
