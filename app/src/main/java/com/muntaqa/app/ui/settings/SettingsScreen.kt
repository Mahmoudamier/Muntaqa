package com.muntaqa.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.muntaqa.app.BuildConfig
import com.muntaqa.app.MainActivity
import com.muntaqa.app.R
import com.muntaqa.app.data.media.MediaAccess
import com.muntaqa.app.data.preferences.AppLanguage
import com.muntaqa.app.data.preferences.AppTheme
import com.muntaqa.app.data.preferences.UserPreferencesRepository
import com.muntaqa.app.di.AppContainer
import com.muntaqa.app.domain.FeedMode
import com.muntaqa.app.domain.PlaybackPlanner
import com.muntaqa.app.ui.Routes
import com.muntaqa.app.ui.ShowSnackbar
import com.muntaqa.app.ui.components.DirectionalChevron
import com.muntaqa.app.ui.components.IconBadge
import com.muntaqa.app.ui.components.SegmentedToggle
import com.muntaqa.app.ui.description
import com.muntaqa.app.ui.label
import com.muntaqa.app.util.findActivity
import com.muntaqa.app.util.formatCount
import com.muntaqa.app.util.formatFileSize
import com.muntaqa.app.util.formatSpeed

@Composable
fun SettingsScreen(
    container: AppContainer,
    access: MediaAccess,
    isRefreshing: Boolean,
    permissionRequested: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onOpenManage: () -> Unit,
    onOpenAbout: () -> Unit,
    onShowSnackbar: ShowSnackbar,
    modifier: Modifier = Modifier,
) {
    val viewModel: SettingsViewModel = viewModel(
        key = "settings_view_model",
        factory = viewModelFactory {
            initializer {
                SettingsViewModel(container.repository, container.preferences, container.thumbnails)
            }
        },
    )
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var showModeDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val versionName = remember { BuildConfig.VERSION_NAME.removeSuffix("-debug") }
    val languageOptions = listOf(
        stringResource(R.string.language_arabic),
        stringResource(R.string.language_english),
    )
    val themeOptions = listOf(
        stringResource(R.string.theme_system),
        stringResource(R.string.theme_light),
        stringResource(R.string.theme_dark),
    )
    val limited = prefs.dailyLimitEnabled && prefs.dailyLimit > 0
    val effectiveLimit = if (prefs.dailyLimit > 0) prefs.dailyLimit else 10

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp),
            )
        }

        // ---------------- Appearance ----------------
        item { SectionTitle(stringResource(R.string.section_appearance)) }
        item {
            SettingsCard {
                SettingsLabeledBlock(title = stringResource(R.string.settings_language)) {
                    SegmentedToggle(
                        options = languageOptions,
                        selectedIndex = if (prefs.language == AppLanguage.ARABIC) 0 else 1,
                        onSelect = { index ->
                            val language = if (index == 0) AppLanguage.ARABIC else AppLanguage.ENGLISH
                            if (language != prefs.language) {
                                viewModel.setLanguage(language) {
                                    activity?.let { MainActivity.restart(it, Routes.SETTINGS) }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                SettingsDivider()
                SettingsLabeledBlock(title = stringResource(R.string.settings_theme)) {
                    SegmentedToggle(
                        options = themeOptions,
                        selectedIndex = AppTheme.entries.indexOf(prefs.theme).coerceAtLeast(0),
                        onSelect = { index -> viewModel.setTheme(AppTheme.entries[index]) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // ---------------- Playback ----------------
        item { SectionTitle(stringResource(R.string.section_playback)) }
        item {
            SettingsCard {
                SettingsActionRow(
                    icon = modeIcon(prefs.feedMode),
                    title = stringResource(R.string.settings_default_mode),
                    description = stringResource(R.string.settings_default_mode_desc),
                    onClick = { showModeDialog = true },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = prefs.feedMode.label(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(2.dp))
                            DirectionalChevron(
                                modifier = Modifier.size(19.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.Speed, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_default_speed),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_default_speed_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PlaybackPlanner.supportedSpeeds.forEach { speed ->
                            SpeedOption(
                                speed = speed,
                                selected = kotlin.math.abs(speed - prefs.playbackSpeed) < 0.001f,
                                onClick = { viewModel.setPlaybackSpeed(speed) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    icon = Icons.Rounded.VolumeOff,
                    title = stringResource(R.string.settings_start_muted),
                    description = stringResource(R.string.settings_start_muted_desc),
                    checked = prefs.startMuted,
                    onCheckedChange = viewModel::setStartMuted,
                )
            }
        }

        // ---------------- Daily session ----------------
        item { SectionTitle(stringResource(R.string.section_session)) }
        item {
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Rounded.Timer,
                    title = stringResource(R.string.settings_daily_limit),
                    description = stringResource(R.string.settings_daily_limit_desc),
                    checked = prefs.dailyLimitEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setDailyLimitConfig(enabled, effectiveLimit)
                    },
                )
                SettingsDivider()
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LimitOptionPill(
                            label = stringResource(R.string.limit_option_5),
                            selected = limited && prefs.dailyLimit == 5,
                            onClick = { viewModel.setDailyLimitConfig(true, 5) },
                            modifier = Modifier.weight(1f),
                        )
                        LimitOptionPill(
                            label = stringResource(R.string.limit_option_10),
                            selected = limited && prefs.dailyLimit == 10,
                            onClick = { viewModel.setDailyLimitConfig(true, 10) },
                            modifier = Modifier.weight(1f),
                        )
                        LimitOptionPill(
                            label = stringResource(R.string.limit_option_15),
                            selected = limited && prefs.dailyLimit == 15,
                            onClick = { viewModel.setDailyLimitConfig(true, 15) },
                            modifier = Modifier.weight(1f),
                        )
                        LimitOptionPill(
                            label = stringResource(R.string.limit_option_none),
                            selected = !limited,
                            onClick = { viewModel.setDailyLimitConfig(false, effectiveLimit) },
                            modifier = Modifier.weight(1.25f),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(
                                    icon = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                    tint = MaterialTheme.colorScheme.primary,
                                    container = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (limited) {
                                            stringResource(
                                                R.string.settings_daily_summary_limited,
                                                formatCount(prefs.todayViewCount),
                                                formatCount(prefs.dailyLimit),
                                            )
                                        } else {
                                            stringResource(
                                                R.string.settings_daily_summary_unlimited,
                                                formatCount(prefs.todayViewCount),
                                            )
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (!limited) {
                                            stringResource(R.string.limit_option_none)
                                        } else if (prefs.todayViewCount >= prefs.dailyLimit) {
                                            stringResource(R.string.settings_daily_done)
                                        } else {
                                            stringResource(
                                                R.string.settings_daily_remaining,
                                                formatCount(prefs.dailyLimit - prefs.todayViewCount),
                                            )
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (limited) {
                                Spacer(Modifier.height(12.dp))
                                val fraction = (prefs.todayViewCount.toFloat() / prefs.dailyLimit.toFloat())
                                    .coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.settings_daily_resets),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // ---------------- Library ----------------
        item { SectionTitle(stringResource(R.string.section_library)) }
        item {
            SettingsCard {
                SettingsActionRow(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.settings_refresh_library),
                    description = stringResource(R.string.settings_refresh_library_desc),
                    onClick = onRefreshLibrary,
                    enabled = !isRefreshing,
                    trailing = {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            DirectionalChevron(
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = stringResource(R.string.settings_manage_folders),
                    description = stringResource(R.string.settings_manage_folders_desc),
                    onClick = onOpenManage,
                )
            }
        }

        // ---------------- Data & privacy ----------------
        item { SectionTitle(stringResource(R.string.section_data)) }
        item {
            SettingsCard {
                SettingsActionRow(
                    icon = Icons.Rounded.Restore,
                    title = stringResource(R.string.settings_reset_history),
                    description = stringResource(R.string.settings_reset_history_desc),
                    onClick = { showResetDialog = true },
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = stringResource(R.string.settings_clear_cache),
                    description = stringResource(R.string.settings_clear_cache_desc),
                    onClick = {
                        viewModel.clearCache { freed ->
                            val message = if (freed > 0L) {
                                context.resources.getString(R.string.cache_cleared_size, formatFileSize(context, freed))
                            } else {
                                context.resources.getString(R.string.cache_empty)
                            }
                            onShowSnackbar(message, null, null)
                        }
                    },
                )
            }
        }

        // ---------------- About ----------------
        item { SectionTitle(stringResource(R.string.section_about)) }
        item {
            SettingsCard {
                SettingsActionRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.settings_about),
                    description = stringResource(R.string.settings_about_desc),
                    onClick = onOpenAbout,
                )
            }
        }

        // ---------------- Privacy note & version ----------------
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = stringResource(R.string.settings_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.settings_version_footer, versionName),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
    }

    if (showModeDialog) {
        ModeChoiceDialog(
            current = prefs.feedMode,
            onSelect = { mode ->
                viewModel.setFeedMode(mode)
                showModeDialog = false
            },
            onDismiss = { showModeDialog = false },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(R.string.dialog_reset_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_reset_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetWatchHistory()
                        onShowSnackbar(context.resources.getString(R.string.history_reset_done), null, null)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.dialog_reset_confirm),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 1.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    )
}

@Composable
private fun SettingsLabeledBlock(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon = icon, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (trailing != null) {
            trailing()
        } else {
            DirectionalChevron(
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon = icon, contentDescription = null)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

@Composable
private fun SpeedOption(
    speed: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = formatSpeed(speed),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LimitOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ModeChoiceDialog(
    current: FeedMode,
    onSelect: (FeedMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.choice_dialog_default_mode_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                FeedMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.RadioButton) { onSelect(mode) }
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = mode == current,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = mode.description(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}

private fun modeIcon(mode: FeedMode): ImageVector = when (mode) {
    FeedMode.RANDOM -> Icons.Rounded.Shuffle
    FeedMode.UNWATCHED -> Icons.Rounded.Visibility
    FeedMode.RECENTLY_WATCHED -> Icons.Rounded.History
}
