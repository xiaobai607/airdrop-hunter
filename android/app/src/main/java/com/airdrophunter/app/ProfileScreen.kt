package com.airdrophunter.app

import android.app.Activity
import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.launch
import com.airdrophunter.app.data.LocalBackupRepository
import com.airdrophunter.app.data.LocalBackupSnapshot
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.airdrophunter.app.ui.components.AppTextButton
import com.airdrophunter.app.ui.components.AppButton
import com.airdrophunter.app.ui.components.AppButtonStyle
import com.airdrophunter.app.ui.components.AppIconButton
import com.airdrophunter.app.ui.theme.AppDesignTokens
import com.airdrophunter.app.ui.components.appPressFeedback
import com.airdrophunter.app.ui.components.AppTextField
import java.util.Locale

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    onLogout: () -> Unit,
    isGuest: Boolean = true,
    onRequireAuth: () -> Unit = {},
    onManageWallets: () -> Unit = {},
    sessionScopeKey: String = "guest",
    vm: ProfileViewModel? = null
) {
    val context = LocalContext.current
    val application = context.applicationContext as AirdropHunterApplication
    val profileViewModel: ProfileViewModel = vm ?: viewModel(
        factory = ProfileViewModelFactory(application.appContainer.profileRepository)
    )
    val state by profileViewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    var showBackupPasswordDialog by remember { mutableStateOf(false) }
    var showImportPasswordDialog by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var backupPasswordConfirm by remember { mutableStateOf("") }
    var importPassword by remember { mutableStateOf("") }
    var selectedBackupUri by remember { mutableStateOf<Uri?>(null) }
    var pendingBackup by remember { mutableStateOf<LocalBackupSnapshot?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var activeProfileDestination by remember { mutableStateOf<ProfileDestination?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val appVersion = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: context.getString(R.string.unknown)
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val password = backupPassword
        backupPassword = ""
        backupPasswordConfirm = ""
        if (uri != null) {
            coroutineScope.launch {
                backupBusy = true
                runCatching { LocalBackupRepository.writeBackup(context, uri, password) }
                    .onSuccess { Toast.makeText(context, context.getString(R.string.profile_backup_saved), Toast.LENGTH_LONG).show() }
                    .onFailure { Toast.makeText(context, it.message ?: context.getString(R.string.profile_backup_failed), Toast.LENGTH_LONG).show() }
                backupBusy = false
            }
        }
    }
    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedBackupUri = uri
            importPassword = ""
            showImportPasswordDialog = true
        } else {
            selectedBackupUri = null
            importPassword = ""
            showImportPasswordDialog = false
        }
    }

    LaunchedEffect(isGuest, sessionScopeKey) { profileViewModel.load(isGuest) }
    val stats = state.stats

    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.profile_heading), modifier = Modifier.weight(1f).semantics { heading() },
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.SemiBold)
            AppIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = context.getString(R.string.profile_settings),
                onClick = { activeProfileDestination = ProfileDestination.SETTINGS }
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (isGuest) "G" else "U", color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (isGuest) stringResource(R.string.profile_guest) else (state.profile?.username ?: stringResource(R.string.profile_account_center)),
                    color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(
                    when {
                        isGuest -> stringResource(R.string.profile_guest_active)
                        state.profile != null -> "ID: " + state.profile!!.uid
                        state.isLoading -> stringResource(R.string.profile_loading)
                        else -> stringResource(R.string.profile_unavailable)
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall, maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.profile_overview), color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp))
        Card(
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(AppDesignTokens.Radius.Lg.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column {
                val hasLedgerEntries = stats.total_interactions > 0 || stats.ledger_project_count > 0
                val hasWinRateSample = stats.evaluated_projects > 0
                Row(Modifier.fillMaxWidth().heightIn(min = 58.dp)) {
                    StatCell(stringResource(R.string.profile_tracked_projects), stats.tracked_projects.toString(), Modifier.weight(1f))
                    Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                    StatCell(
                        if (!hasWinRateSample) stringResource(R.string.profile_win_rate_sample) else if (stats.usd_profit_complete) stringResource(R.string.profile_win_rate) else stringResource(R.string.profile_estimated_win_rate),
                        if (hasWinRateSample) String.format(Locale.US, "%.1f%%", stats.win_rate) else stringResource(R.string.profile_no_sample),
                        Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                    StatCell(
                        stringResource(R.string.profile_total_gas),
                        if (hasLedgerEntries) String.format(Locale.US, "%.2f", stats.ledger_total_gas_cost) else stringResource(R.string.profile_no_ledger),
                        Modifier.weight(1f), if (hasLedgerEntries) "USD" else ""
                    )
                    Box(Modifier.width(1.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
                    StatCell(
                        stringResource(R.string.profile_actual_income),
                        when {
                            !hasLedgerEntries -> stringResource(R.string.profile_no_ledger)
                            stats.usd_profit_complete -> String.format(Locale.US, "%.2f", stats.ledger_total_actual_reward)
                            else -> stringResource(R.string.profile_estimate_incomplete)
                        },
                        Modifier.weight(1f), if (hasLedgerEntries && stats.usd_profit_complete) "USD" else ""
                    )
                }
                val netProfitLabel = when {
                    !hasLedgerEntries -> stringResource(R.string.profile_no_ledger)
                    stats.usd_profit_complete -> String.format(Locale.US, "%.2f", stats.ledger_net_profit) + " USD"
                    else -> stringResource(R.string.profile_estimate_incomplete)
                }
                Text(
                    stringResource(R.string.profile_summary, stats.ledger_project_count, netProfitLabel, stats.completed_projects, stats.ledger_interaction_days),
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppDesignTokens.Radius.Lg.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(0.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.profile_data_transfer), color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                AppButton(
                    text = if (backupBusy) stringResource(R.string.profile_processing) else stringResource(R.string.profile_backup),
                    onClick = { showBackupPasswordDialog = true },
                    enabled = !backupBusy,
                    loading = backupBusy
                )
                AppButton(
                    text = stringResource(R.string.profile_import),
                    onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                    enabled = !backupBusy,
                    style = AppButtonStyle.SECONDARY
                )
                Text(
                    stringResource(R.string.profile_backup_help),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (isGuest) {
            Text(
                stringResource(R.string.profile_guest_backup_notice),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (state.hasError && !isGuest) {
            Text(stringResource(R.string.profile_stats_error), color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.profile_settings_management), color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppDesignTokens.Radius.Lg.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    SettingRow(stringResource(R.string.profile_settings), Icons.Outlined.Settings) { activeProfileDestination = ProfileDestination.SETTINGS }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(stringResource(R.string.profile_security), Icons.Outlined.Security) { activeProfileDestination = ProfileDestination.SECURITY }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(stringResource(R.string.profile_notifications), Icons.Outlined.Notifications) { activeProfileDestination = ProfileDestination.NOTIFICATIONS }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(stringResource(R.string.profile_wallets), Icons.Outlined.Wallet, onManageWallets)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(stringResource(R.string.profile_about), Icons.Outlined.Info) { showAboutDialog = true }
                }
            }
        }
        if (showAboutDialog) {
            AlertDialog(
                onDismissRequest = { showAboutDialog = false },
                title = { Text(stringResource(R.string.profile_about_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.profile_about_description),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.profile_version, appVersion), color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium)
                    }
                },
                confirmButton = {
                    AppTextButton(onClick = { showAboutDialog = false }) { Text(stringResource(R.string.profile_got_it)) }
                }
            )
        }

        if (showLanguageDialog) {
            AlertDialog(
                onDismissRequest = { showLanguageDialog = false },
                title = { Text(context.getString(R.string.language_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(context.getString(R.string.language_change_note),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AppTextButton(
                            onClick = {
                                AppLocale.setLanguage(context, "en")
                                showLanguageDialog = false
                                (context as? Activity)?.recreate()
                            }
                        ) { Text(context.getString(R.string.language_english)) }
                        AppTextButton(
                            onClick = {
                                AppLocale.setLanguage(context, "zh-CN")
                                showLanguageDialog = false
                                (context as? Activity)?.recreate()
                            }
                        ) { Text(context.getString(R.string.language_chinese)) }
                    }
                },
                confirmButton = {
                    AppTextButton(onClick = { showLanguageDialog = false }) {
                        Text(context.getString(R.string.cancel))
                    }
                }
            )
        }

        if (showBackupPasswordDialog) {
            AlertDialog(
                onDismissRequest = { showBackupPasswordDialog = false; backupPassword = ""; backupPasswordConfirm = "" },
                title = { Text(stringResource(R.string.backup_password_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.backup_password_help))
                        AppTextField(
                            value = backupPassword, onValueChange = { backupPassword = it },
                            placeholder = stringResource(R.string.backup_password_hint),
                            visualTransformation = PasswordVisualTransformation()
                        )
                        AppTextField(
                            value = backupPasswordConfirm, onValueChange = { backupPasswordConfirm = it },
                            placeholder = stringResource(R.string.backup_password_confirm),
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                },
                confirmButton = {
                    AppTextButton(
                        enabled = backupPassword.length >= 8 && backupPassword == backupPasswordConfirm && !backupBusy,
                        onClick = {
                            showBackupPasswordDialog = false
                            createBackupLauncher.launch("DropPilot-backup.ahbackup")
                        }
                    ) { Text(stringResource(R.string.common_continue)) }
                },
                dismissButton = { AppTextButton(onClick = { showBackupPasswordDialog = false; backupPassword = ""; backupPasswordConfirm = "" }) { Text(stringResource(R.string.cancel)) } }
            )
        }

        if (showImportPasswordDialog) {
            AlertDialog(
                onDismissRequest = { showImportPasswordDialog = false; importPassword = ""; selectedBackupUri = null },
                title = { Text(stringResource(R.string.backup_import_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.backup_import_help))
                        AppTextField(
                            value = importPassword, onValueChange = { importPassword = it },
                            placeholder = stringResource(R.string.backup_password_hint),
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                },
                confirmButton = {
                    AppTextButton(
                        enabled = importPassword.length >= 8 && selectedBackupUri != null && !backupBusy,
                        onClick = {
                            val uri = selectedBackupUri ?: return@AppTextButton
                            val password = importPassword
                            showImportPasswordDialog = false
                            coroutineScope.launch {
                                backupBusy = true
                                runCatching { LocalBackupRepository.readBackup(context, uri, password) }
                                    .onSuccess { pendingBackup = it; showRestoreConfirmDialog = true }
                                    .onFailure { Toast.makeText(context, it.message ?: context.getString(R.string.backup_file_read_error), Toast.LENGTH_LONG).show() }
                                backupBusy = false
                            }
                            importPassword = ""
                        }
                    ) { Text(stringResource(R.string.backup_verify)) }
                },
                dismissButton = { AppTextButton(onClick = { showImportPasswordDialog = false; importPassword = ""; selectedBackupUri = null }) { Text(stringResource(R.string.cancel)) } }
            )
        }

        if (showRestoreConfirmDialog && pendingBackup != null) {
            val backup = pendingBackup!!
            AlertDialog(
                onDismissRequest = { showRestoreConfirmDialog = false; pendingBackup = null; selectedBackupUri = null },
                title = { Text(stringResource(R.string.backup_restore_title)) },
                text = {
                    Text(stringResource(R.string.backup_restore_summary, java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(backup.createdAt)), backup.totalRecords))
                },
                confirmButton = {
                    AppTextButton(
                        enabled = !backupBusy,
                        onClick = {
                            showRestoreConfirmDialog = false
                            coroutineScope.launch {
                                backupBusy = true
                                runCatching { LocalBackupRepository.restore(backup) }
                                    .onSuccess {
                                        profileViewModel.load(isGuest)
                                        Toast.makeText(context, context.getString(R.string.backup_import_success), Toast.LENGTH_LONG).show()
                                    }
                                    .onFailure { Toast.makeText(context, it.message ?: context.getString(R.string.backup_import_failure), Toast.LENGTH_LONG).show() }
                                backupBusy = false
                                pendingBackup = null
                                selectedBackupUri = null
                            }
                        }
                    ) { Text(stringResource(R.string.backup_confirm_import)) }
                },
                dismissButton = { AppTextButton(onClick = { showRestoreConfirmDialog = false; pendingBackup = null; selectedBackupUri = null }) { Text(stringResource(R.string.cancel)) } }
            )
        }
    }
    activeProfileDestination?.let { destination ->
        ProfileDestinationDialog(destination = destination, onDismiss = { activeProfileDestination = null }, onOpenLanguageSettings = { showLanguageDialog = true })
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier, suffix: String = "") {
    Column(modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium,
            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        Text(
            text = if (suffix.isBlank()) value else "$value $suffix",
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            softWrap = true
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(Modifier.fillMaxWidth().height(52.dp)
        .appPressFeedback(onClick = onClick, scale = 1f),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(32.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
        }
        Text(title, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium)
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f))
    }
}
