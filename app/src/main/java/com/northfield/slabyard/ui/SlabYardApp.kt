package com.northfield.slabyard.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.northfield.slabyard.R
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.slabyard.domain.model.AppTab
import com.northfield.slabyard.ui.components.ProUpgradeSheet
import com.northfield.slabyard.ui.screens.BidLedgerScreen
import com.northfield.slabyard.ui.screens.CalculatorWorkspaceScreen
import com.northfield.slabyard.ui.screens.MixPresetsAndAiScreen
import com.northfield.slabyard.ui.screens.SettingsAndSyncScreen
import com.northfield.slabyard.ui.theme.SlabYardTheme
import com.northfield.slabyard.widget.PourTimerNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlabYardApp(viewModel: SlabYardViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val photoPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                viewModel.parsePhotoOrSampleSketch(uri)
            }
        }
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.startOrAdvancePourTimer()
        }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(state.generatedBidPdf) {
        val pdfFile = state.generatedBidPdf ?: return@LaunchedEffect
        shareGeneratedFile(
            context,
            pdfFile,
            "application/pdf",
            context.getString(R.string.chooser_share_pdf_bid),
        )
        viewModel.clearGeneratedPdf()
    }

    SlabYardTheme(
        darkThemeOverride = state.preferences.darkThemeOverride,
        dynamicColor = state.preferences.useDynamicColor,
    ) {
        Box(modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.brand_header_title),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        },
                        colors =
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                titleContentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        actions = {
                            TextButton(
                                onClick = { viewModel.openPaywall() },
                                modifier = Modifier.testTag("top_pro_badge_button"),
                            ) {
                                Text(
                                    text =
                                        if (state.entitlement.isPro) {
                                            stringResource(R.string.badge_pro_active)
                                        } else {
                                            stringResource(R.string.badge_pro)
                                        },
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        },
                    )
                },
                bottomBar = {
                    SlabYardBottomNav(selectedTab = state.selectedTab, onSelectTab = viewModel::selectTab)
                },
            ) { innerPadding ->
                SlabYardTabContent(
                    state = state,
                    viewModel = viewModel,
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onRequestNotifyPerm = {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                )
            }

            if (state.showPaywallSheet) {
                ProUpgradeSheet(
                    entitlement = state.entitlement,
                    onDismiss = viewModel::dismissPaywall,
                    onSelectPlan = viewModel::launchPurchase,
                    onRestorePurchases = viewModel::restorePurchases,
                    onToggleDebugPreview = viewModel::setDebugPreviewPro,
                )
            }
        }
    }
}

@Composable
private fun SlabYardBottomNav(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        AppTab.entries.forEach { tab ->
            val icon =
                when (tab) {
                    AppTab.TAKEOFF -> Icons.Default.Architecture
                    AppTab.LEDGER -> Icons.AutoMirrored.Filled.ReceiptLong
                    AppTab.MIX_AI -> Icons.Default.Factory
                    AppTab.SYNC_PRO -> Icons.Default.CloudSync
                }
                val tabLabel =
                    when (tab) {
                        AppTab.TAKEOFF -> stringResource(R.string.tab_takeoff)
                        AppTab.LEDGER -> stringResource(R.string.tab_ledger)
                        AppTab.MIX_AI -> stringResource(R.string.tab_mix_ai)
                        AppTab.SYNC_PRO -> stringResource(R.string.tab_sync_pro)
                    }
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tabLabel) },
                label = { Text(tabLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun SlabYardTabContent(
    state: SlabYardUiState,
    viewModel: SlabYardViewModel,
    onPickPhoto: () -> Unit,
    onRequestNotifyPerm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    when (state.selectedTab) {
        AppTab.TAKEOFF ->
            CalculatorWorkspaceScreen(
                state = state,
                onSelectShape = viewModel::selectShape,
                onUpdateInput = viewModel::updateClipboard,
                onSaveToLedger = viewModel::saveCurrentToLedger,
                onShareDispatch = {
                    shareTextIntent(
                        context,
                        viewModel.buildDispatcherSummaryText(),
                        context.getString(R.string.chooser_share_dispatch),
                    )
                },
                onTogglePourTimer = {
                    if (state.pourTimerRemainingSeconds > 0) {
                        viewModel.stopPourTimer()
                    } else if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !PourTimerNotificationHelper.hasNotificationPermission(context)
                    ) {
                        onRequestNotifyPerm()
                    } else {
                        viewModel.startOrAdvancePourTimer()
                    }
                },
                modifier = modifier,
            )
        AppTab.LEDGER ->
            BidLedgerScreen(
                state = state,
                onSelectProject = viewModel::selectActiveProject,
                onCreateProject = viewModel::createProject,
                onLoadEntry = viewModel::loadLedgerEntryToClipboard,
                onDeleteEntry = viewModel::deleteLedgerEntry,
                onExportCsv = {
                    val csv = viewModel.exportLedgerCsv()
                    coroutineScope.launch {
                        val file =
                            withContext(Dispatchers.IO) {
                                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                                File(dir, "slabyard-ledger.csv").apply { writeText(csv) }
                            }
                        shareGeneratedFile(
                            context,
                            file,
                            "text/csv",
                            context.getString(R.string.chooser_share_csv),
                        )
                    }
                },
                onExportBackupJson = {
                    coroutineScope.launch {
                        shareTextIntent(
                            context,
                            viewModel.exportBackupJson(),
                            context.getString(R.string.chooser_share_backup),
                        )
                    }
                },
                onGenerateProPdfBid = viewModel::generateClientBidPdf,
                modifier = modifier,
            )
        AppTab.MIX_AI ->
            MixPresetsAndAiScreen(
                state = state,
                onPickPhotoForAi = onPickPhoto,
                onRunSampleAiParse = { viewModel.parsePhotoOrSampleSketch(null) },
                onApplyAiDraft = viewModel::applyAiDraftToClipboard,
                onApplyPreset = viewModel::applySupplierPreset,
                onAddPreset = viewModel::addSupplierPreset,
                onOpenPaywall = viewModel::openPaywall,
                modifier = modifier,
            )
        AppTab.SYNC_PRO ->
            SettingsAndSyncScreen(
                state = state,
                onOpenPaywall = viewModel::openPaywall,
                onRestorePurchases = viewModel::restorePurchases,
                onToggleDebugPreviewPro = viewModel::setDebugPreviewPro,
                onSignInWithGoogle = viewModel::signInWithGoogle,
                onSignOut = viewModel::signOut,
                onSyncNow = viewModel::syncCloudBackup,
                onRestoreFromCloud = viewModel::restoreCloudBackup,
                onSaveLetterhead = viewModel::saveLetterhead,
                onSetDarkOverride = viewModel::setDarkThemeOverride,
                onSetDynamicColor = viewModel::setDynamicColor,
                modifier = modifier,
            )
    }
}

private fun shareGeneratedFile(
    context: Context,
    file: File,
    mimeType: String,
    chooserTitle: String,
) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}

private fun shareTextIntent(
    context: Context,
    text: String,
    chooserTitle: String,
) {
    runCatching {
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
