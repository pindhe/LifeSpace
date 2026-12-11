package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import com.example.data.local.*
import com.example.localization.LocalStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LifeSpaceCard
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class NotesFilter { ALL, PINNED, FAVORITES, ARCHIVED }

@Composable
fun NotesScreen(
    viewModel: LifeSpaceViewModel,
    openEditorTrigger: Int = 0
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val notebooks by viewModel.notebooks.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(NotesFilter.ALL) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }

    var showNoteEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showNotebookDialog by remember { mutableStateOf(false) }
    var notePendingDelete by remember { mutableStateOf<NoteEntity?>(null) }

    LaunchedEffect(openEditorTrigger) {
        if (openEditorTrigger > 0) {
            editingNote = null
            showNoteEditor = true
        }
    }

    val folders = remember(notes, notebooks) {
        (listOf("General", "Work", "Personal", "Study") +
            notebooks.map { it.folderName } +
            notes.map { it.folderName }).distinct()
    }

    val filteredNotes = remember(notes, searchQuery, activeFilter, selectedFolder, settings.hideArchivedNotes) {
        notes.filter { note ->
            val matchesSearch = searchQuery.isBlank() ||
                note.title.contains(searchQuery, ignoreCase = true) ||
                note.content.contains(searchQuery, ignoreCase = true) ||
                note.tagsCsv.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                NotesFilter.ALL -> if (settings.hideArchivedNotes) !note.isArchived else true
                NotesFilter.PINNED -> note.isPinned && !note.isArchived
                NotesFilter.FAVORITES -> note.isFavorite && !note.isArchived
                NotesFilter.ARCHIVED -> note.isArchived
            }
            val matchesFolder = selectedFolder == null || note.folderName == selectedFolder
            matchesSearch && matchesFilter && matchesFolder
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingNote = null
                    showNoteEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_note_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = strings.newNote)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.navNotes, style = MaterialTheme.typography.headlineMedium)
                TextButton(
                    onClick = { showNotebookDialog = true },
                    modifier = Modifier.testTag("new_notebook_button")
                ) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.newNotebook)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchNotes) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = activeFilter == NotesFilter.ALL,
                        onClick = { activeFilter = NotesFilter.ALL },
                        label = { Text(strings.allNotes) }
                    )
                }
                item {
                    FilterChip(
                        selected = activeFilter == NotesFilter.PINNED,
                        onClick = { activeFilter = NotesFilter.PINNED },
                        label = { Text(strings.pinned) }
                    )
                }
                item {
                    FilterChip(
                        selected = activeFilter == NotesFilter.FAVORITES,
                        onClick = { activeFilter = NotesFilter.FAVORITES },
                        label = { Text(strings.favorites) }
                    )
                }
                item {
                    FilterChip(
                        selected = activeFilter == NotesFilter.ARCHIVED,
                        onClick = { activeFilter = NotesFilter.ARCHIVED },
                        label = { Text(strings.archived) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    AssistChip(
                        onClick = { selectedFolder = null },
                        label = { Text("${strings.folder}: ${strings.all}") }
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

            Spacer(modifier = Modifier.height(8.dp))
            if (filteredNotes.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        icon = Icons.Outlined.Description,
                        title = strings.emptyNotesTitle,
                        body = strings.emptyNotesBody,
                        actionLabel = strings.newNote,
                        onAction = {
                            editingNote = null
                            showNoteEditor = true
                        },
                        testTag = "empty_notes_state"
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        val dateStr = Instant.ofEpochMilli(note.updatedAt)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))

                        LifeSpaceCard(
                            onClick = {
                                editingNote = note
                                showNoteEditor = true
                            },
                            modifier = Modifier.testTag("note_card_${note.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = note.folderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (note.noteType == NoteType.CHECKLIST.name) {
                                        Icon(
                                            Icons.Outlined.Checklist,
                                            contentDescription = strings.checklistNote,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (note.linkedRecordingId != null) {
                                        Icon(
                                            Icons.Outlined.Mic,
                                            contentDescription = strings.voiceMemo,
                                            tint = ext.warning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.saveNote(note.copy(isPinned = !note.isPinned), false) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                            contentDescription = strings.pinNote,
                                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else ext.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.saveNote(note.copy(isFavorite = !note.isFavorite), false) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            if (note.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = strings.favoriteNote,
                                            tint = if (note.isFavorite) ext.warning else ext.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { notePendingDelete = note },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = strings.delete,
                                            tint = ext.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            if (note.noteType == NoteType.CHECKLIST.name) {
                                val items = viewModel.parseChecklist(note.checklistJson)
                                Text(
                                    text = "${items.count { it.isChecked }}/${items.size} ${strings.checklistNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.secondaryText
                                )
                            } else if (note.content.isNotBlank()) {
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.secondaryText,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNoteEditor) {
        NoteEditorSheet(
            initial = editingNote,
            folders = folders,
            viewModel = viewModel,
            onDismiss = { showNoteEditor = false },
            onSave = { note, isNew ->
                viewModel.saveNote(note, isNew)
                showNoteEditor = false
            }
        )
    }

    if (showNotebookDialog) {
        var nbTitle by remember { mutableStateOf("") }
        var nbFolder by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNotebookDialog = false },
            title = { Text(strings.newNotebook) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nbTitle,
                        onValueChange = { nbTitle = it },
                        label = { Text(strings.notebooks) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = nbFolder,
                        onValueChange = { nbFolder = it },
                        label = { Text(strings.folder) },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveNotebook(nbTitle, nbFolder)
                    showNotebookDialog = false
                }) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotebookDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    notePendingDelete?.let { note ->
        ConfirmDeleteDialog(
            title = strings.confirmDelete,
            message = strings.confirmDeleteMsg,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                viewModel.deleteNote(note.id)
                notePendingDelete = null
            },
            onDismiss = { notePendingDelete = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    initial: NoteEntity?,
    folders: List<String>,
    viewModel: LifeSpaceViewModel,
    onDismiss: () -> Unit,
    onSave: (NoteEntity, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()

    val noteId = remember { initial?.id ?: viewModel.newId() }
    var currentStep by remember { mutableIntStateOf(1) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var folderName by remember { mutableStateOf(initial?.folderName ?: folders.firstOrNull() ?: "General") }
    var noteType by remember {
        mutableStateOf(initial?.let { runCatching { NoteType.valueOf(it.noteType) }.getOrNull() } ?: NoteType.TEXT)
    }
    var checklist by remember { mutableStateOf(initial?.let { viewModel.parseChecklist(it.checklistJson) } ?: emptyList()) }
    var newCheckText by remember { mutableStateOf("") }
    var tagsCsv by remember { mutableStateOf(initial?.tagsCsv ?: "") }
    var attachmentUris by remember {
        mutableStateOf(initial?.attachmentUrisCsv?.split(",")?.filter { it.isNotBlank() } ?: emptyList())
    }
    var linkedRecordingId by remember { mutableStateOf(initial?.linkedRecordingId) }
    var isPinned by remember { mutableStateOf(initial?.isPinned ?: false) }
    var isFavorite by remember { mutableStateOf(initial?.isFavorite ?: false) }
    var isArchived by remember { mutableStateOf(initial?.isArchived ?: false) }
    var showValidationError by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            uri?.let { attachmentUris = (attachmentUris + it.toString()).distinct() }
        }
    )

    // Auto-save whenever editing an existing note with non-blank title
    LaunchedEffect(title, content, checklist, folderName, isPinned, isFavorite, isArchived, attachmentUris, linkedRecordingId) {
        if (initial != null && title.isNotBlank()) {
            kotlinx.coroutines.delay(500)
            viewModel.saveNote(
                initial.copy(
                    title = title.trim(),
                    content = content,
                    folderName = folderName,
                    noteType = noteType.name,
                    checklistJson = viewModel.serializeChecklist(checklist),
                    tagsCsv = tagsCsv,
                    attachmentUrisCsv = attachmentUris.joinToString(","),
                    linkedRecordingId = linkedRecordingId,
                    isPinned = isPinned,
                    isFavorite = isFavorite,
                    isArchived = isArchived
                ),
                isNew = false
            )
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initial == null) strings.newNote else strings.edit,
                    style = MaterialTheme.typography.headlineSmall
                )
                if (initial != null) {
                    Text(
                        text = strings.autoSaved,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.success
                    )
                }
            }

            com.example.ui.components.WizardStepHeader(
                currentStep = currentStep,
                stepOneLabel = strings.stepNoteInfo,
                stepTwoLabel = strings.stepNoteOptions,
                stepCounterLabel = if (currentStep == 1) strings.stepOneOfTwo else strings.stepTwoOfTwo,
                modifier = Modifier.testTag("note_wizard_header")
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStep == 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = noteType == NoteType.TEXT,
                            onClick = { noteType = NoteType.TEXT },
                            label = { Text(strings.textNote) }
                        )
                        FilterChip(
                            selected = noteType == NoteType.CHECKLIST,
                            onClick = { noteType = NoteType.CHECKLIST },
                            label = { Text(strings.checklistNote) }
                        )
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; showValidationError = false },
                        label = { Text(strings.noteTitle) },
                        isError = showValidationError,
                        supportingText = if (showValidationError) {
                            { Text(strings.titleRequiredError) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input")
                    )

                    if (noteType == NoteType.TEXT) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(onClick = { content += "\n• " }) {
                                Text("• List")
                            }
                            FilledTonalButton(onClick = { content += "**bold** " }) {
                                Text("B")
                            }
                            FilledTonalButton(onClick = { content += "# Heading\n" }) {
                                Text("H1")
                            }
                        }
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            label = { Text(strings.noteContent) },
                            minLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("note_content_input")
                        )
                    } else {
                        checklist.forEachIndexed { idx, item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.isChecked,
                                    onCheckedChange = { checked ->
                                        checklist = checklist.toMutableList().also {
                                            it[idx] = item.copy(isChecked = checked)
                                        }
                                    }
                                )
                                Text(item.text, modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    checklist = checklist.toMutableList().also { it.removeAt(idx) }
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = strings.delete)
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newCheckText,
                                onValueChange = { newCheckText = it },
                                placeholder = { Text(strings.addChecklistItem) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalIconButton(onClick = {
                                if (newCheckText.isNotBlank()) {
                                    checklist = checklist + ChecklistItem(text = newCheckText.trim())
                                    newCheckText = ""
                                }
                            }) {
                                Icon(Icons.Default.Add, contentDescription = strings.addChecklistItem)
                            }
                        }
                    }
                } else {
                    LifeSpaceCard(containerColor = ext.secondarySurface) {
                        Text(title.trim(), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (noteType == NoteType.CHECKLIST) {
                                "${checklist.size} ${strings.checklistNote}"
                            } else {
                                content.ifBlank { strings.textNote }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.secondaryText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(strings.status, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isPinned,
                            onClick = { isPinned = !isPinned },
                            label = { Text(strings.pinNote) }
                        )
                        FilterChip(
                            selected = isFavorite,
                            onClick = { isFavorite = !isFavorite },
                            label = { Text(strings.favoriteNote) }
                        )
                        FilterChip(
                            selected = isArchived,
                            onClick = { isArchived = !isArchived },
                            label = { Text(strings.archiveNote) }
                        )
                    }

                    Text(strings.folder, style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(folders) { f ->
                            FilterChip(
                                selected = folderName == f,
                                onClick = { folderName = f },
                                label = { Text(f) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = tagsCsv,
                        onValueChange = { tagsCsv = it },
                        label = { Text(strings.tagsHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(strings.attachments, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.attachImage)
                        }
                    }
                    if (attachmentUris.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(attachmentUris) { uriStr ->
                                AsyncImage(
                                    model = Uri.parse(uriStr),
                                    contentDescription = strings.attachments,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }

                    if (recordings.isNotEmpty()) {
                        Text(strings.attachRecording, style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recordings) { rec ->
                                FilterChip(
                                    selected = linkedRecordingId == rec.id,
                                    onClick = {
                                        linkedRecordingId = if (linkedRecordingId == rec.id) null else rec.id
                                    },
                                    label = { Text(rec.title) }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = ext.border)

            if (currentStep == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_step1_cancel_button")
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                showValidationError = true
                            } else {
                                currentStep = 2
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_step1_next_button")
                    ) {
                        Text(strings.next)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { currentStep = 1 },
                        modifier = Modifier.testTag("note_step2_back_button")
                    ) {
                        Text(strings.back)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_step2_cancel_button")
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            val entity = NoteEntity(
                                id = noteId,
                                folderName = folderName,
                                title = title.trim(),
                                content = content,
                                noteType = noteType.name,
                                checklistJson = viewModel.serializeChecklist(checklist),
                                tagsCsv = tagsCsv.trim(),
                                attachmentUrisCsv = attachmentUris.joinToString(","),
                                linkedRecordingId = linkedRecordingId,
                                isPinned = isPinned,
                                isFavorite = isFavorite,
                                isArchived = isArchived,
                                createdAt = initial?.createdAt ?: System.currentTimeMillis()
                            )
                            onSave(entity, initial == null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_note_button")
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}
