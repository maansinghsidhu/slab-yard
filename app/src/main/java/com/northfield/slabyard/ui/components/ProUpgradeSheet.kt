package com.northfield.slabyard.ui.components

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.slabyard.R
import com.northfield.slabyard.data.billing.EntitlementState
import com.northfield.slabyard.domain.model.ProPlanTier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUpgradeSheet(
    entitlement: EntitlementState,
    onDismiss: () -> Unit,
    onSelectPlan: (Activity, ProPlanTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPreview: (Boolean) -> Unit,
) {
    val activity = LocalActivity.current
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .semantics { testTagsAsResourceId = true }
                    .testTag("pro_upgrade_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.paywall_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.paywall_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )

            ProFeaturesBullets()

            if (entitlement.isPendingPurchase) {
                Surface(
                    color = colors.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.paywall_pending_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            ProPlanTier.entries.forEach { tier ->
                val price = entitlement.products[tier]?.formattedPrice ?: tier.fallbackPrice
                ProTierOptionRow(
                    tier = tier,
                    formattedPrice = price,
                    onSelect = { if (activity != null) onSelectPlan(activity, tier) },
                )
            }

            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("restore_purchases_button"),
            ) {
                Text(stringResource(R.string.paywall_restore_purchases))
            }

            OfflinePreviewToggleCard(
                checked = entitlement.isDebugPreviewPro,
                onToggle = onToggleDebugPreview,
            )

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.paywall_close))
            }
        }
    }
}

@Composable
private fun ProFeaturesBullets() {
    val features =
        listOf(
            stringResource(R.string.paywall_feature_ai),
            stringResource(R.string.paywall_feature_pdf),
            stringResource(R.string.paywall_feature_sync),
            stringResource(R.string.paywall_feature_presets),
        )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        features.forEach { line -> Text("• $line", style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun ProTierOptionRow(
    tier: ProPlanTier,
    formattedPrice: String,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isBestValue = tier == ProPlanTier.YEARLY
    Surface(
        color = if (isBestValue) colors.primaryContainer else colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier =
            Modifier
                .fillMaxWidth()
                .border(
                    width = if (isBestValue) 2.dp else 1.dp,
                    color = if (isBestValue) colors.primary else colors.outlineVariant,
                    shape = MaterialTheme.shapes.medium,
                ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text =
                        if (isBestValue) {
                            stringResource(R.string.paywall_tier_best_value_fmt, tier.displayName)
                        } else {
                            tier.displayName
                        },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isBestValue) colors.onPrimaryContainer else colors.onSurface,
                )
                Text(
                    text = formattedPrice,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isBestValue) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            }
            Button(
                onClick = onSelect,
                modifier = Modifier.heightIn(min = 48.dp).testTag("buy_${tier.productId}"),
            ) {
                Text(stringResource(R.string.paywall_select))
            }
        }
    }
}

@Composable
private fun OfflinePreviewToggleCard(
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, MaterialTheme.shapes.small),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(stringResource(R.string.offline_pro_preview_title), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.paywall_offline_preview_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("debug_pro_preview_toggle"),
            )
        }
    }
}
