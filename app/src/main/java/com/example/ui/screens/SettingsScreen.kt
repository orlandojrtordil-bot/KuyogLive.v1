package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.LocalUserEntity
import com.example.data.local.StorageCounts
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.SearchScope
import com.example.data.prefs.StudyLanguage
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.VoiceGender
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.KuyogCard
import com.example.ui.components.OverlineLabel
import com.example.ui.components.PillSecondaryButton
import com.example.ui.mascot.MascotKind
import com.example.ui.theme.LocalKuyogColors
import com.example.ui.theme.TabularNumberTextStyle
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    user: LocalUserEntity?,
    preferences: UserPreferences,
    storageCounts: StorageCounts,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit = {},
    onSetStudyLanguage: (StudyLanguage) -> Unit = onSetAppLanguage,
    onSetSearchScope: (SearchScope) -> Unit = {},
    onSetMascot: (MascotKind) -> Unit,
    onSetVoiceGender: (VoiceGender) -> Unit,
    onSetAutoSpeak: (Boolean) -> Unit,
    onSetSoundMuted: (Boolean) -> Unit,
    onSetDemoMode: (Boolean) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onUpdateProfileAndGoals: (displayName: String, goalName: String, calories: Int, hydrationMl: Int) -> Unit,
    onClearHistory: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenPlay: () -> Unit,
    onLogOut: () -> Unit,
    onDeleteAllData: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalKuyogColors.current

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showEditGoalsDialog by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showLogOutConfirm by remember { mutableStateOf(false) }
    var showDeleteDataConfirm by remember { mutableStateOf(false) }

    var apiKeyInput by remember(preferences.optionalGeminiApiKey) {
        mutableStateOf(preferences.optionalGeminiApiKey)
    }
    var revealApiKey by remember { mutableStateOf(false) }

    val displayName = user?.displayName ?: "Guest Learner"
    val loginLabel = user?.usernameOrEmail ?: "guest@local"

    val hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
            .testTag("settings_screen")
    ) {
        if (preferences.demoMode) {
            item { DemoModeBanner() }
        }

        // Centered Settings Header with Back Arrow
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .minimumInteractiveComponentSize()
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Profile Card
        item {
            KuyogCard(onClick = { showEditProfileDialog = true }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = displayName.firstOrNull()?.uppercase() ?: "K",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = loginLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Edit profile",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Preferences Group
        item {
            KuyogCard {
                OverlineLabel(text = "PREFERENCES")
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val active = preferences.themeMode == mode
                        val labelText = mode.name.lowercase().replaceFirstChar { it.uppercase() }
                        FilterChip(
                            selected = active,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(labelText) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("theme_${mode.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Companion Language",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppLanguage.entries) { lang ->
                        FilterChip(
                            selected = preferences.appLanguage == lang,
                            onClick = { onSetAppLanguage(lang) },
                            label = { Text(lang.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Default Search Scope",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SearchScope.entries) { scope ->
                        FilterChip(
                            selected = preferences.defaultSearchScope == scope,
                            onClick = { onSetSearchScope(scope) },
                            label = { Text(scope.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = ext.cardBorder)
                SettingsSwitchRow(
                    title = "Reduce Motion",
                    subtitle = "Displays calm static mascot frames",
                    checked = preferences.reduceMotion,
                    onCheckedChange = onSetReduceMotion,
                    testTag = "settings_reduce_motion"
                )
                HorizontalDivider(color = ext.cardBorder)
                SettingsActionRow(
                    icon = Icons.Rounded.Slideshow,
                    title = "Replay Onboarding",
                    subtitle = "Review walkthrough and companion guide",
                    onClick = onReplayOnboarding
                )
            }
        }

        // Voice & Companion Group
        item {
            KuyogCard {
                OverlineLabel(text = "VOICE AND COMPANION")
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Active Companion",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MascotKind.entries.forEach { kind ->
                        FilterChip(
                            selected = preferences.selectedMascot == kind,
                            onClick = { onSetMascot(kind) },
                            label = { Text(kind.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_mascot_${kind.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Voice Profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VoiceGender.entries.forEach { gender ->
                        FilterChip(
                            selected = preferences.voiceGender == gender,
                            onClick = { onSetVoiceGender(gender) },
                            label = { Text("${gender.label} (${gender.profileName})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = ext.cardBorder)
                SettingsSwitchRow(
                    title = "Auto-Speak Replies",
                    subtitle = "Read aloud after new replies",
                    checked = preferences.autoSpeak,
                    onCheckedChange = onSetAutoSpeak
                )
                HorizontalDivider(color = ext.cardBorder)
                SettingsSwitchRow(
                    title = "Mute Chimes",
                    subtitle = "Silence gentle tap and splash chimes",
                    checked = preferences.soundMuted,
                    onCheckedChange = onSetSoundMuted
                )
                HorizontalDivider(color = ext.cardBorder)
                SettingsActionRow(
                    icon = Icons.Rounded.PlayArrow,
                    title = "Open Play & Copy Face",
                    subtitle = "Interactive mascot stage and facial mirroring",
                    onClick = onOpenPlay
                )
            }
        }

        // AI and Connectivity Group
        item {
            KuyogCard {
                OverlineLabel(text = "AI AND CONNECTIVITY")
                Spacer(Modifier.height(4.dp))
                SettingsSwitchRow(
                    title = "Offline Demo Mode",
                    subtitle = "Uses offline sample guides labeled DEMO MODE ACTIVE",
                    checked = preferences.demoMode,
                    onCheckedChange = onSetDemoMode,
                    testTag = "settings_demo_mode"
                )
                HorizontalDivider(color = ext.cardBorder)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Optional Gemini API Key Override",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Firebase AI Logic is configured by default. Optionally supply your own key stored only on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    placeholder = { Text("Paste optional Gemini API key") },
                    singleLine = true,
                    visualTransformation = if (revealApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { revealApiKey = !revealApiKey },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (revealApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (revealApiKey) "Hide key" else "Reveal key"
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = ext.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillSecondaryButton(
                        text = "Save Key",
                        onClick = { onSaveApiKey(apiKeyInput) },
                        leadingIcon = Icons.Rounded.AutoAwesome,
                        modifier = Modifier.weight(1f)
                    )
                    PillSecondaryButton(
                        text = "Clear Key",
                        onClick = {
                            apiKeyInput = ""
                            onSaveApiKey("")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Goals Group
        item {
            KuyogCard {
                OverlineLabel(text = "GOALS")
                Spacer(Modifier.height(6.dp))
                SettingsActionRow(
                    icon = Icons.Rounded.FitnessCenter,
                    title = preferences.goalName,
                    subtitle = "${preferences.dailyCalorieGoal} kcal • ${preferences.dailyHydrationMlGoal} ml daily target",
                    onClick = { showEditGoalsDialog = true }
                )
            }
        }

        // Data and Storage Group
        item {
            KuyogCard {
                OverlineLabel(text = "DATA AND STORAGE")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${storageCounts.total} saved items on device",
                    style = MaterialTheme.typography.titleMedium.merge(TabularNumberTextStyle),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Chats: ${storageCounts.chats} • Workouts: ${storageCounts.workouts} • Scans: ${storageCounts.scans} • Bookmarks: ${storageCounts.bookmarks}",
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumberTextStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = ext.cardBorder)
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "Clear History",
                    subtitle = "Remove chats, workout logs, scans, and bookmarks",
                    onClick = { showClearHistoryConfirm = true }
                )
            }
        }

        // Permissions and App Info
        item {
            KuyogCard {
                OverlineLabel(text = "PERMISSIONS AND APP INFO")
                Spacer(Modifier.height(6.dp))
                SettingsActionRow(
                    icon = Icons.Rounded.Security,
                    title = "Device Permissions",
                    subtitle = "Location: ${if (hasLocation) "Granted" else "Off"} • Camera: ${if (hasCamera) "Granted" else "Off"} • Mic: ${if (hasMic) "Granted" else "Off"}",
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                        runCatching { context.startActivity(intent) }
                    }
                )
                HorizontalDivider(color = ext.cardBorder)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "KuyogLive v1.0",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Local Room storage & Firebase AI Logic",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Support and Session (Log Out + Separate Red Delete Data)
        item {
            KuyogCard {
                OverlineLabel(text = "SUPPORT AND SESSION")
                Spacer(Modifier.height(6.dp))
                SettingsActionRow(
                    icon = Icons.Rounded.Logout,
                    title = "Log Out",
                    subtitle = "Sign out while keeping local profiles and records",
                    onClick = { showLogOutConfirm = true },
                    testTag = "settings_logout_row"
                )
                HorizontalDivider(color = ext.cardBorder)
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteForever,
                    title = "Delete Data",
                    subtitle = "Permanently erase local profile, records, and preferences",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteDataConfirm = true },
                    testTag = "settings_delete_data_row"
                )
            }
        }
    }

    if (showEditProfileDialog) {
        var nameDraft by remember { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Display Name") },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Display name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfileAndGoals(
                        nameDraft,
                        preferences.goalName,
                        preferences.dailyCalorieGoal,
                        preferences.dailyHydrationMlGoal
                    )
                    showEditProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEditGoalsDialog) {
        var goalDraft by remember { mutableStateOf(preferences.goalName) }
        var calDraft by remember { mutableStateOf(preferences.dailyCalorieGoal.toString()) }
        var hydDraft by remember { mutableStateOf(preferences.dailyHydrationMlGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showEditGoalsDialog = false },
            title = { Text("Edit Daily Goals") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = goalDraft, onValueChange = { goalDraft = it }, label = { Text("Focus goal") }, singleLine = true)
                    OutlinedTextField(value = calDraft, onValueChange = { calDraft = it.filter(Char::isDigit) }, label = { Text("Daily calories (kcal)") }, singleLine = true)
                    OutlinedTextField(value = hydDraft, onValueChange = { hydDraft = it.filter(Char::isDigit) }, label = { Text("Daily hydration (ml)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfileAndGoals(
                        displayName,
                        goalDraft,
                        calDraft.toIntOrNull() ?: preferences.dailyCalorieGoal,
                        hydDraft.toIntOrNull() ?: preferences.dailyHydrationMlGoal
                    )
                    showEditGoalsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoalsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearHistoryConfirm = false },
            title = { Text("Clear Local History?") },
            text = { Text("This removes saved chats, workouts, bookmarks, and scan history for this profile.") },
            confirmButton = {
                TextButton(onClick = {
                    showClearHistoryConfirm = false
                    onClearHistory()
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showLogOutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogOutConfirm = false },
            title = { Text("Log Out?") },
            text = { Text("You will return to Sign In. Your local profiles and saved records remain intact.") },
            confirmButton = {
                TextButton(onClick = {
                    showLogOutConfirm = false
                    onLogOut()
                }) { Text("Log Out") }
            },
            dismissButton = {
                TextButton(onClick = { showLogOutConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDataConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteDataConfirm = false },
            title = { Text("Delete All Data?") },
            text = { Text("This permanently deletes your local profile, workout logs, scans, bookmarks, and preferences.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDataConfirm = false
                    onDeleteAllData()
                }) {
                    Text("Delete Data", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDataConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tint
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (tint == MaterialTheme.colorScheme.error) tint.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = tint.copy(alpha = 0.7f)
        )
    }
}
