package com.northfield.slabyard.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.slabyard.BuildConfig
import com.northfield.slabyard.R
import com.northfield.slabyard.ui.SlabYardUiState

@Composable
fun SettingsAndSyncScreen(
    state: SlabYardUiState,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPreviewPro: (Boolean) -> Unit,
    onSignInWithGoogle: (Activity) -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onSaveLetterhead: (company: String, license: String, terms: String) -> Unit,
    onSetDarkOverride: (Boolean?) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_sync_screen"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ProBillingCard(
                state = state,
                onOpenPaywall = onOpenPaywall,
                onRestorePurchases = onRestorePurchases,
                onToggleDebugPreviewPro = onToggleDebugPreviewPro,
            )
        }
        item {
            CrewCloudSyncCard(
                state = state,
                onSignInWithGoogle = onSignInWithGoogle,
                onSignOut = onSignOut,
                onSyncNow = onSyncNow,
                onRestoreFromCloud = onRestoreFromCloud,
            )
        }
        item {
            LetterheadCard(state = state, onSaveLetterhead = onSaveLetterhead)
        }
        item {
            AppearanceAndPrivacyCard(
                state = state,
                onSetDarkOverride = onSetDarkOverride,
                onSetDynamicColor = onSetDynamicColor,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProBillingCard(
    state: SlabYardUiState,
    onOpenPaywall: () -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPreviewPro: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.section_pro_billing), style = MaterialTheme.typography.labelLarge)
            Text(
                text = stringResource(R.string.label_active_plan_fmt, state.entitlement.activePlanLabel),
                style = MaterialTheme.typography.titleMedium,
                color = if (state.entitlement.isPro) colors.primary else colors.onSurface,
                modifier = Modifier.testTag("active_plan_label"),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenPaywall,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("open_paywall_button"),
                ) {
                    Text(
                        if (state.entitlement.isPro) {
                            stringResource(R.string.action_manage_pro)
                        } else {
                            stringResource(R.string.action_upgrade_pro)
                        },
                    )
                }
                OutlinedButton(onClick = onRestorePurchases, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_restore_purchases))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        stringResource(R.string.offline_pro_preview_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        stringResource(R.string.settings_offline_preview_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.entitlement.isDebugPreviewPro,
                    onCheckedChange = onToggleDebugPreviewPro,
                    modifier = Modifier.testTag("settings_pro_preview_switch"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CrewCloudSyncCard(
    state: SlabYardUiState,
    onSignInWithGoogle: (Activity) -> Unit,
    onSignOut: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
) {
    val activity = LocalActivity.current
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.section_crew_sync), style = MaterialTheme.typography.labelLarge)
            Text(
                text =
                    if (state.cloudSync.signedInEmail != null) {
                        stringResource(
                            R.string.sync_signed_in_fmt,
                            state.cloudSync.signedInEmail,
                            BuildConfig.FIREBASE_TENANT_ID,
                        )
                    } else {
                        stringResource(R.string.sync_offline_desc_fmt, BuildConfig.FIRESTORE_DATABASE_ID)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            state.cloudSync.statusMessage?.let { msg ->
                Text(msg, style = MaterialTheme.typography.bodySmall, color = colors.secondary)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.cloudSync.signedInUid == null) {
                    Button(
                        onClick = { if (activity != null) onSignInWithGoogle(activity) },
                        enabled = !state.cloudSync.isBusy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("google_signin_button"),
                    ) { Text(stringResource(R.string.action_sign_in_google)) }
                } else {
                    FilledTonalButton(
                        onClick = onSyncNow,
                        enabled = !state.cloudSync.isBusy,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.action_push_backup)) }
                    OutlinedButton(
                        onClick = onRestoreFromCloud,
                        enabled = !state.cloudSync.isBusy,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.action_pull_backup)) }
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
            }
        }
    }
}

@Composable
private fun LetterheadCard(
    state: SlabYardUiState,
    onSaveLetterhead: (company: String, license: String, terms: String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var companyName by remember(state.preferences.companyName) { mutableStateOf(state.preferences.companyName) }
    var companyLicense by remember(state.preferences.companyLicense) {
        mutableStateOf(state.preferences.companyLicense)
    }
    var bidTerms by remember(state.preferences.bidTerms) { mutableStateOf(state.preferences.bidTerms) }

    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.section_pdf_letterhead), style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = companyName,
                onValueChange = { companyName = it },
                label = { Text(stringResource(R.string.label_company_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = companyLicense,
                onValueChange = { companyLicense = it },
                label = { Text(stringResource(R.string.label_license_phone)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = bidTerms,
                onValueChange = { bidTerms = it },
                label = { Text(stringResource(R.string.label_bid_terms)) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onSaveLetterhead(companyName, companyLicense, bidTerms) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_save_letterhead))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceAndPrivacyCard(
    state: SlabYardUiState,
    onSetDarkOverride: (Boolean?) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.section_appearance_privacy), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.preferences.darkThemeOverride == null,
                    onClick = { onSetDarkOverride(null) },
                    label = { Text(stringResource(R.string.theme_system)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = state.preferences.darkThemeOverride == false,
                    onClick = { onSetDarkOverride(false) },
                    label = { Text(stringResource(R.string.theme_sun_glare_light)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = state.preferences.darkThemeOverride == true,
                    onClick = { onSetDarkOverride(true) },
                    label = { Text(stringResource(R.string.theme_night_pour_dark)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.label_dynamic_color),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Switch(checked = state.preferences.useDynamicColor, onCheckedChange = onSetDynamicColor)
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL)))
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_privacy_policy))
            }
        }
    }
}
