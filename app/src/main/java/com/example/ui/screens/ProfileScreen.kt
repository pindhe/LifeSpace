package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.TaskStatus
import com.example.data.preferences.AppLanguage
import com.example.data.preferences.ThemeMode
import com.example.localization.LocalStrings
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.LifeSpaceCard
import com.example.ui.theme.LocalLifeSpaceColors
import com.example.viewmodel.LifeSpaceViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: LifeSpaceViewModel,
    onNavigateFeature: (String) -> Unit
) {
    val strings = LocalStrings.current
    val ext = LocalLifeSpaceColors.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val syncQueue by viewModel.syncQueue.collectAsStateWithLifecycle()

    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            uri?.let {
                viewModel.updateProfile(
                    fullName = settings.fullName,
                    email = settings.email,
                    photoUri = it.toString(),
                    invalidEmailMsg = strings.invalidEmailError,
                    savedMsg = strings.profileSaved
                )
            }
        }
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    val completedTasksCount = tasks.count { it.status == TaskStatus.COMPLETED.name }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 32.dp)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.testTag("profile_header_title")
            )
        }

        // Executive Profile Identity Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, ext.border),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .clickable {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (settings.profilePhotoUri.isNotBlank()) {
                                    AsyncImage(
                                        model = Uri.parse(settings.profilePhotoUri),
                                        contentDescription = settings.fullName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = settings.fullName.take(1).uppercase(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = settings.fullName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = settings.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = strings.offlineReady,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditProfileSheet = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f))
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(
                                    Icons.Outlined.Edit,
                                    contentDescription = strings.editProfile,
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Clean 3-column metrics summary strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatColumn(value = "$completedTasksCount", label = strings.tasksCompleted)
                        VerticalDivider(modifier = Modifier.height(34.dp), color = ext.border)
                        ProfileStatColumn(value = "${notes.size}", label = strings.navNotes)
                        VerticalDivider(modifier = Modifier.height(34.dp), color = ext.border)
                        ProfileStatColumn(value = "${habits.size}", label = strings.habitsTitle)
                    }
                }
            }
        }

        // Workspace Tools Group
        item {
            LifeSpaceCard {
                Text(strings.workspaceTools, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ProfileNavRow(
                    icon = Icons.Outlined.TrackChanges,
                    iconTint = ext.success,
                    title = strings.habitsTitle,
                    subtitle = "${habits.size}",
                    onClick = { onNavigateFeature("habits") }
                )
                HorizontalDivider(color = ext.border)
                ProfileNavRow(
                    icon = Icons.Outlined.Mic,
                    iconTint = ext.warning,
                    title = strings.recordingsTitle,
                    onClick = { onNavigateFeature("recordings") }
                )
                HorizontalDivider(color = ext.border)
                ProfileNavRow(
                    icon = Icons.Outlined.FolderOpen,
                    iconTint = ext.cyan,
                    title = strings.filesTitle,
                    onClick = { onNavigateFeature("documents") }
                )
                HorizontalDivider(color = ext.border)
                ProfileNavRow(
                    icon = Icons.Outlined.BarChart,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = strings.analyticsTitle,
                    onClick = { onNavigateFeature("analytics") }
                )
            }
        }

        // Appearance & Language Card
        item {
            LifeSpaceCard {
                Text(strings.themeSettings, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        modifier = Modifier.testTag("theme_light_chip")
                    ) { Text(strings.lightMode, maxLines = 1) }
                    SegmentedButton(
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        modifier = Modifier.testTag("theme_dark_chip")
                    ) { Text(strings.darkMode, maxLines = 1) }
                    SegmentedButton(
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        modifier = Modifier.testTag("theme_system_chip")
                    ) { Text(strings.systemTheme, maxLines = 1) }
                }

                Spacer(Modifier.height(16.dp))
                Text(strings.languageSettings, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = settings.language == AppLanguage.EN,
                        onClick = { viewModel.setLanguage(AppLanguage.EN) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("lang_en_chip")
                    ) { Text(strings.englishLang, maxLines = 1) }
                    SegmentedButton(
                        selected = settings.language == AppLanguage.SO,
                        onClick = { viewModel.setLanguage(AppLanguage.SO) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("lang_so_chip")
                    ) { Text(strings.somaliLang, maxLines = 1) }
                }
            }
        }

        // Notifications & Privacy Group
        item {
            LifeSpaceCard {
                Text(strings.notificationPrefs, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                SettingToggleRow(
                    icon = Icons.Outlined.TaskAlt,
                    label = strings.taskReminders,
                    checked = settings.taskRemindersEnabled,
                    onCheckedChange = {
                        if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.updateNotificationPrefs(
                            it, settings.eventRemindersEnabled, settings.habitRemindersEnabled, settings.dailyPlanReminderEnabled
                        )
                    }
                )
                SettingToggleRow(
                    icon = Icons.Outlined.Event,
                    label = strings.eventReminders,
                    checked = settings.eventRemindersEnabled,
                    onCheckedChange = {
                        viewModel.updateNotificationPrefs(
                            settings.taskRemindersEnabled, it, settings.habitRemindersEnabled, settings.dailyPlanReminderEnabled
                        )
                    }
                )
                SettingToggleRow(
                    icon = Icons.Outlined.NotificationsActive,
                    label = strings.habitReminders,
                    checked = settings.habitRemindersEnabled,
                    onCheckedChange = {
                        viewModel.updateNotificationPrefs(
                            settings.taskRemindersEnabled, settings.eventRemindersEnabled, it, settings.dailyPlanReminderEnabled
                        )
                    }
                )
                SettingToggleRow(
                    icon = Icons.Outlined.WbSunny,
                    label = strings.dailyPlanReminders,
                    checked = settings.dailyPlanReminderEnabled,
                    onCheckedChange = {
                        viewModel.updateNotificationPrefs(
                            settings.taskRemindersEnabled, settings.eventRemindersEnabled, settings.habitRemindersEnabled, it
                        )
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = ext.border)
                Text(strings.privacySettings, style = MaterialTheme.typography.titleMedium)
                SettingToggleRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = strings.hideArchivedInList,
                    checked = settings.hideArchivedNotes,
                    onCheckedChange = { viewModel.setHideArchivedNotes(it) }
                )
            }
        }

        // Account, Sync & Security Card
        item {
            LifeSpaceCard {
                Text(strings.accountSettings, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val lastSyncStr = if (settings.lastSyncEpochMs > 0L) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(settings.lastSyncEpochMs))
                } else {
                    "${strings.pendingQueueCount}: ${syncQueue.size}"
                }
                ProfileNavRow(
                    icon = Icons.Outlined.Sync,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = strings.syncSettings,
                    subtitle = lastSyncStr,
                    onClick = { showSyncDialog = true },
                    modifier = Modifier.testTag("open_sync_settings_row")
                )
                HorizontalDivider(color = ext.border)
                ProfileNavRow(
                    icon = Icons.Outlined.Lock,
                    iconTint = ext.purple,
                    title = strings.changePassword,
                    onClick = { showPasswordDialog = true },
                    modifier = Modifier.testTag("change_password_button")
                )
                HorizontalDivider(color = ext.border)
                ProfileNavRow(
                    icon = Icons.Outlined.AccountCircle,
                    iconTint = ext.cyan,
                    title = if (settings.isLoggedIn) strings.logout else strings.signIn,
                    onClick = {
                        if (settings.isLoggedIn) viewModel.logout() else showAuthDialog = true
                    }
                )
                HorizontalDivider(color = ext.border)
                ProfileNavRow(
                    icon = Icons.Outlined.DeleteForever,
                    iconTint = MaterialTheme.colorScheme.error,
                    title = strings.deleteAccount,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("delete_account_button")
                )
            }
        }
    }

    if (showEditProfileSheet) {
        var editName by remember { mutableStateOf(settings.fullName) }
        var editEmail by remember { mutableStateOf(settings.email) }
        ModalBottomSheet(onDismissRequest = { showEditProfileSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.editProfile, style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text(strings.fullName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                OutlinedTextField(
                    value = editEmail,
                    onValueChange = { editEmail = it },
                    label = { Text(strings.emailAddress) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_email_input")
                )
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.changePhoto)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showEditProfileSheet = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            val ok = viewModel.updateProfile(
                                fullName = editName,
                                email = editEmail,
                                photoUri = settings.profilePhotoUri,
                                invalidEmailMsg = strings.invalidEmailError,
                                savedMsg = strings.profileSaved
                            )
                            if (ok) showEditProfileSheet = false
                        },
                        modifier = Modifier.weight(1f).testTag("save_profile_button")
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }

    if (showSyncDialog) {
        var serverUrl by remember(settings.backendBaseUrl) { mutableStateOf(settings.backendBaseUrl) }
        AlertDialog(
            onDismissRequest = { showSyncDialog = false },
            title = { Text(strings.syncSettings) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingToggleRow(
                        icon = Icons.Outlined.Sync,
                        label = strings.autoSyncLabel,
                        checked = settings.autoSyncEnabled,
                        onCheckedChange = { viewModel.updateSyncConfig(it, serverUrl) }
                    )
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text(strings.serverUrlLabel) },
                        singleLine = true
                    )
                    Text(
                        text = "${strings.pendingQueueCount}: ${syncQueue.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.secondaryText
                    )
                    TextButton(onClick = {
                        showSyncDialog = false
                        showAuthDialog = true
                    }) {
                        Text(if (settings.accessToken.isBlank()) strings.signIn else "JWT Connected")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateSyncConfig(settings.autoSyncEnabled, serverUrl)
                        viewModel.syncNow()
                        showSyncDialog = false
                    },
                    modifier = Modifier.testTag("sync_now_button")
                ) {
                    Text(strings.syncNow)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSyncDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showPasswordDialog) {
        var currentPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(strings.changePassword) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPw,
                        onValueChange = { currentPw = it },
                        label = { Text(strings.currentPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPw,
                        onValueChange = { newPw = it },
                        label = { Text(strings.newPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ok = viewModel.changePassword(
                        current = currentPw,
                        next = newPw,
                        errorMsg = strings.passwordMismatchError,
                        successMsg = strings.passwordUpdated
                    )
                    if (ok) showPasswordDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showAuthDialog) {
        var authEmail by remember { mutableStateOf(settings.email) }
        var authPw by remember { mutableStateOf("") }
        var authName by remember { mutableStateOf(settings.fullName) }
        var isRegister by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAuthDialog = false },
            title = { Text(if (isRegister) strings.createAccount else strings.signIn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isRegister) {
                        OutlinedTextField(
                            value = authName,
                            onValueChange = { authName = it },
                            label = { Text(strings.fullName) },
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = authEmail,
                        onValueChange = { authEmail = it },
                        label = { Text(strings.emailAddress) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = authPw,
                        onValueChange = { authPw = it },
                        label = { Text(strings.newPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    TextButton(onClick = { isRegister = !isRegister }) {
                        Text(if (isRegister) strings.signIn else strings.createAccount)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (authEmail.isNotBlank() && authPw.length >= 6) {
                        viewModel.signInRemoteOrLocal(
                            email = authEmail.trim(),
                            password = authPw,
                            fullNameIfRegister = if (isRegister) authName.trim() else null
                        )
                        showAuthDialog = false
                    }
                }) { Text(if (isRegister) strings.createAccount else strings.signIn) }
            },
            dismissButton = {
                TextButton(onClick = { showAuthDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = strings.deleteAccount,
            message = strings.deleteAccountMsg,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = {
                viewModel.deleteWorkspaceAndAccount()
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun ProfileStatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalLifeSpaceColors.current.secondaryText
        )
    }
}

@Composable
private fun ProfileNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalLifeSpaceColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.secondaryText)
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = ext.secondaryText)
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val ext = LocalLifeSpaceColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = ext.secondaryText, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
