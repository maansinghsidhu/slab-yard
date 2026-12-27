package com.northfield.slabyard.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.northfield.slabyard.data.ai.AiTakeoffRepository
import com.northfield.slabyard.data.ai.FirebaseAiTakeoffRepository
import com.northfield.slabyard.data.billing.EntitlementRepository
import com.northfield.slabyard.data.billing.EntitlementState
import com.northfield.slabyard.data.billing.PlayBillingEntitlementRepository
import com.northfield.slabyard.data.export.PdfBidGenerator
import com.northfield.slabyard.data.export.PourExportCodec
import com.northfield.slabyard.data.export.SlabYardBackupEnvelope
import com.northfield.slabyard.data.local.SlabYardPreferencesDataStore
import com.northfield.slabyard.data.local.SlabYardRepository
import com.northfield.slabyard.data.local.SlabYardUserPreferences
import com.northfield.slabyard.data.sync.CloudSyncRepository
import com.northfield.slabyard.data.sync.CloudSyncState
import com.northfield.slabyard.data.sync.FirebaseCloudSyncRepository
import com.northfield.slabyard.domain.engine.ConcreteMathEngine
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.AiTakeoffDraft
import com.northfield.slabyard.domain.model.AppTab
import com.northfield.slabyard.domain.model.PourCalculationResult
import com.northfield.slabyard.domain.model.PourLedgerEntry
import com.northfield.slabyard.domain.model.PourProject
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.ProPlanTier
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.domain.model.SupplierMixPreset
import com.northfield.slabyard.widget.PourTimerNotificationHelper
import com.northfield.slabyard.widget.SlabYardGlanceWidget
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class SlabYardUiState(
    val selectedTab: AppTab = AppTab.TAKEOFF,
    val clipboardInput: SlabElementInput = SlabElementInput(),
    val calculation: PourCalculationResult = ConcreteMathEngine.calculate(SlabElementInput()),
    val projects: List<PourProject> = emptyList(),
    val activeProjectId: String = SlabYardUserPreferences.DEFAULT_PROJECT_ID,
    val ledgerEntries: List<PourLedgerEntry> = emptyList(),
    val supplierPresets: List<SupplierMixPreset> = emptyList(),
    val preferences: SlabYardUserPreferences = SlabYardUserPreferences(),
    val entitlement: EntitlementState = EntitlementState(),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val aiDraft: AiTakeoffDraft? = null,
    val isAiParsing: Boolean = false,
    val pourTimerRemainingSeconds: Int = 0,
    val showPaywallSheet: Boolean = false,
    val generatedBidPdf: File? = null,
    val snackbarMessage: String? = null,
) {
    val activeProject: PourProject
        get() =
            projects.firstOrNull { it.id == activeProjectId }
                ?: projects.firstOrNull()
                ?: PourProject(
                    id = activeProjectId,
                    name = "Active Job Site",
                    updatedAtEpochMs = 0L,
                )

    val projectLedgerEntries: List<PourLedgerEntry>
        get() = ledgerEntries.filter { it.projectId == activeProject.id }
}

private data class DataCoreSnapshot(
    val tab: AppTab,
    val prefs: SlabYardUserPreferences,
    val localClip: SlabElementInput?,
    val projects: List<PourProject>,
    val entries: List<PourLedgerEntry>,
)

private data class ServiceSnapshot(
    val presets: List<SupplierMixPreset>,
    val entitlement: EntitlementState,
    val sync: CloudSyncState,
    val aiDraft: AiTakeoffDraft?,
    val aiBusy: Boolean,
)

private data class EphemeralUiSnapshot(
    val timerSeconds: Int,
    val paywallVisible: Boolean,
    val pdfFile: File?,
    val snackbar: String?,
    val debugProOverride: Boolean?,
)

class SlabYardViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val preferencesStore: SlabYardPreferencesDataStore = SlabYardPreferencesDataStore(application),
    private val repository: SlabYardRepository = SlabYardRepository(application),
    private val entitlementRepository: EntitlementRepository =
        PlayBillingEntitlementRepository(application, preferencesStore),
    private val aiTakeoffRepository: AiTakeoffRepository = FirebaseAiTakeoffRepository(application),
    private val cloudSyncRepository: CloudSyncRepository =
        FirebaseCloudSyncRepository(application, repository),
    private val pdfBidGenerator: PdfBidGenerator = PdfBidGenerator(application),
) : AndroidViewModel(application) {
    private val selectedTabFlow =
        MutableStateFlow(
            savedStateHandle.get<String>(KEY_SELECTED_TAB)?.let { name ->
                AppTab.entries.firstOrNull { it.name == name }
            } ?: AppTab.TAKEOFF,
        )
    private val aiDraftFlow = MutableStateFlow<AiTakeoffDraft?>(null)
    private val aiBusyFlow = MutableStateFlow(false)
    private val paywallVisibleFlow =
        MutableStateFlow(savedStateHandle.get<Boolean>(KEY_PAYWALL_VISIBLE) ?: false)
    private val generatedPdfFlow = MutableStateFlow<File?>(null)
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val timerRemainingSecFlow = MutableStateFlow(0)
    private val localClipboardFlow = MutableStateFlow<SlabElementInput?>(null)
    private val debugProOverrideFlow = MutableStateFlow<Boolean?>(null)

    private val dataCoreFlow =
        combine(
            selectedTabFlow,
            preferencesStore.preferencesFlow,
            localClipboardFlow,
            repository.projectsFlow,
            repository.allLedgerEntriesFlow,
        ) { tab, prefs, localClip, projects, entries ->
            DataCoreSnapshot(tab, prefs, localClip, projects, entries)
        }

    private val serviceFlow =
        combine(
            repository.supplierPresetsFlow,
            entitlementRepository.state,
            cloudSyncRepository.state,
            aiDraftFlow,
            aiBusyFlow,
        ) { presets, entitlement, sync, aiDraft, aiBusy ->
            ServiceSnapshot(presets, entitlement, sync, aiDraft, aiBusy)
        }

    private val ephemeralFlow =
        combine(
            timerRemainingSecFlow,
            paywallVisibleFlow,
            generatedPdfFlow,
            snackbarFlow,
            debugProOverrideFlow,
        ) { timerSec, paywall, pdf, snackbar, debugPro ->
            EphemeralUiSnapshot(timerSec, paywall, pdf, snackbar, debugPro)
        }

    val uiState: StateFlow<SlabYardUiState> =
        combine(dataCoreFlow, serviceFlow, ephemeralFlow) { core, services, ui ->
            val activeInput = core.localClip ?: core.prefs.activeClipboardInput
            val effectiveEntitlement =
                if (ui.debugProOverride != null && !services.entitlement.hasPlayPurchase) {
                    services.entitlement.copy(
                        isDebugPreviewPro = ui.debugProOverride,
                        activePlanLabel = if (ui.debugProOverride) "Pro Preview (Test)" else "Free Offline",
                    )
                } else {
                    services.entitlement
                }
            SlabYardUiState(
                selectedTab = core.tab,
                clipboardInput = activeInput,
                calculation = ConcreteMathEngine.calculate(activeInput),
                projects = core.projects,
                activeProjectId = core.prefs.activeProjectId,
                ledgerEntries = core.entries,
                supplierPresets = services.presets,
                preferences = core.prefs,
                entitlement = effectiveEntitlement,
                cloudSync = services.sync,
                aiDraft = services.aiDraft,
                isAiParsing = services.aiBusy,
                pourTimerRemainingSeconds = ui.timerSeconds,
                showPaywallSheet = ui.paywallVisible,
                generatedBidPdf = ui.pdfFile,
                snackbarMessage = ui.snackbar ?: services.entitlement.statusMessage,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SlabYardUiState(),
        )

    init {
        viewModelScope.launch {
            repository.ensureSeededDefaults()
            entitlementRepository.connectAndRefresh()
        }
        viewModelScope.launch {
            while (true) {
                val endMs = uiState.value.preferences.pourTimerEndEpochMs
                val remaining =
                    if (endMs > System.currentTimeMillis()) {
                        ((endMs - System.currentTimeMillis()) / 1000L).toInt()
                    } else {
                        0
                    }
                timerRemainingSecFlow.value = remaining
                delay(1_000L)
            }
        }
    }

    fun onResume() {
        viewModelScope.launch {
            entitlementRepository.reconcilePurchases()
            cloudSyncRepository.refreshSession()
        }
    }

    override fun onCleared() {
        entitlementRepository.close()
        super.onCleared()
    }

    fun selectTab(tab: AppTab) {
        savedStateHandle[KEY_SELECTED_TAB] = tab.name
        selectedTabFlow.value = tab
    }

    fun updateClipboard(transform: (SlabElementInput) -> SlabElementInput) {
        val existing = localClipboardFlow.value
        if (existing != null) {
            val updated = transform(existing)
            localClipboardFlow.value = updated
            viewModelScope.launch {
                preferencesStore.saveActiveClipboard(updated)
                SlabYardGlanceWidget.refreshAll(getApplication())
            }
        } else {
            val snapshot = uiState.value.preferences.activeClipboardInput
            val immediate = transform(snapshot)
            localClipboardFlow.value = immediate
            viewModelScope.launch {
                val persisted = preferencesStore.getSnapshot().activeClipboardInput
                val updated = transform(persisted)
                localClipboardFlow.value = updated
                preferencesStore.saveActiveClipboard(updated)
                SlabYardGlanceWidget.refreshAll(getApplication())
            }
        }
    }

    fun selectShape(shape: PourShape) {
        updateClipboard { current ->
            val defaultName =
                when (shape) {
                    PourShape.RECTANGULAR_SLAB -> "Rectangular Slab"
                    PourShape.L_SHAPED_SLAB -> "L-Shape Patio Slab"
                    PourShape.MONOLITHIC_SLAB -> "Monolithic Haunch Slab"
                    PourShape.STRIP_FOOTING -> "Perimeter Strip Footing"
                    PourShape.SONOTUBE_PIER -> "Sonotube Pier Footings"
                }
            current.copy(shape = shape, name = defaultName)
        }
    }

    fun saveCurrentToLedger() {
        val state = uiState.value
        val input = state.clipboardInput
        val result = state.calculation
        viewModelScope.launch {
            repository.saveLedgerEntry(
                projectId = state.activeProject.id,
                input = input,
                result = result,
            )
            snackbarFlow.value =
                "Saved ${input.name} (${FeetInchParser.formatDecimal(result.orderCubicYards)} yd³) to Bid Ledger."
        }
    }

    fun loadLedgerEntryToClipboard(entry: PourLedgerEntry) {
        localClipboardFlow.value = entry.input
        selectedTabFlow.value = AppTab.TAKEOFF
        viewModelScope.launch {
            preferencesStore.saveActiveClipboard(entry.input)
            SlabYardGlanceWidget.refreshAll(getApplication())
        }
        snackbarFlow.value = "Loaded ${entry.input.name} into calculator."
    }

    fun deleteLedgerEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteLedgerEntry(entryId)
            snackbarFlow.value = "Removed entry from Bid Ledger."
        }
    }

    fun createProject(
        name: String,
        clientName: String,
        siteAddress: String,
    ) {
        if (name.isBlank()) return
        val newProject =
            PourProject(
                id = UUID.randomUUID().toString(),
                name = name.trim().take(60),
                clientName = clientName.trim().take(60),
                siteAddress = siteAddress.trim().take(80),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        viewModelScope.launch {
            repository.upsertProject(newProject)
            preferencesStore.setActiveProjectId(newProject.id)
            snackbarFlow.value = "Switched active job to ${newProject.name}."
        }
    }

    fun selectActiveProject(projectId: String) {
        viewModelScope.launch {
            preferencesStore.setActiveProjectId(projectId)
        }
    }

    fun applySupplierPreset(preset: SupplierMixPreset) {
        updateClipboard { current ->
            current.copy(
                psiRating = preset.psiRating,
                pricePerYardUsd = preset.pricePerYardUsd,
                truckCapacityYd3 = preset.truckCapacityYd3,
            )
        }
        selectedTabFlow.value = AppTab.TAKEOFF
        snackbarFlow.value =
            "Applied ${preset.supplierName} (${preset.psiRating} PSI @ $${preset.pricePerYardUsd}/yd³)."
    }

    fun addSupplierPreset(
        supplierName: String,
        psiRating: Int,
        pricePerYardUsd: Double,
        truckCapacityYd3: Double,
    ) {
        if (supplierName.isBlank()) return
        val preset =
            SupplierMixPreset(
                id = UUID.randomUUID().toString(),
                supplierName = supplierName.trim().take(50),
                psiRating = psiRating.coerceIn(2500, 8000),
                pricePerYardUsd = pricePerYardUsd.coerceIn(50.0, 900.0),
                truckCapacityYd3 = truckCapacityYd3.coerceIn(5.0, 12.0),
                notes = "Custom plant preset",
            )
        viewModelScope.launch {
            repository.upsertSupplierPreset(preset)
            snackbarFlow.value = "Added plant preset ${preset.supplierName}."
        }
    }

    fun parsePhotoOrSampleSketch(imageUri: Uri?) {
        if (!uiState.value.entitlement.isPro) {
            paywallVisibleFlow.value = true
            return
        }
        viewModelScope.launch {
            aiBusyFlow.value = true
            val draft = aiTakeoffRepository.parsePhotoToTakeoff(imageUri)
            aiDraftFlow.value = draft
            aiBusyFlow.value = false
            snackbarFlow.value = "Parsed takeoff via ${draft.sourceLabel}."
        }
    }

    fun applyAiDraftToClipboard(draft: AiTakeoffDraft) {
        updateClipboard { current ->
            current.copy(
                name = draft.title,
                shape = draft.shape,
                lengthFt = draft.lengthFt,
                widthFt = draft.widthFt,
                thicknessIn = draft.thicknessIn,
                haunchWidthIn = draft.haunchWidthIn,
                haunchDepthIn = draft.haunchDepthIn,
                pierDiameterIn = draft.pierDiameterIn,
                pierDepthIn = draft.pierDepthIn,
                pierCount = draft.pierCount,
                rebarSize = draft.rebarSize,
                rebarSpacing = draft.rebarSpacing,
                pricePerYardUsd = draft.pricePerYardUsd,
                psiRating = draft.psiRating,
            )
        }
        selectedTabFlow.value = AppTab.TAKEOFF
        snackbarFlow.value = "Applied parsed sketch to Field Clipboard."
    }

    fun generateClientBidPdf() {
        val state = uiState.value
        if (!state.entitlement.isPro) {
            paywallVisibleFlow.value = true
            return
        }
        val entries =
            state.projectLedgerEntries.ifEmpty {
                listOf(
                    PourLedgerEntry(
                        id = "live-clipboard",
                        projectId = state.activeProject.id,
                        input = state.clipboardInput,
                        result = state.calculation,
                        updatedAtEpochMs = System.currentTimeMillis(),
                    ),
                )
            }
        viewModelScope.launch {
            val file =
                pdfBidGenerator.generatePourBidPdf(
                    project = state.activeProject,
                    entries = entries,
                    companyName = state.preferences.companyName,
                    companyLicense = state.preferences.companyLicense,
                    bidTerms = state.preferences.bidTerms,
                )
            generatedPdfFlow.value = file
            snackbarFlow.value = "Generated client PDF bid: ${file.name}"
        }
    }

    fun clearGeneratedPdf() {
        generatedPdfFlow.value = null
    }

    fun buildDispatcherSummaryText(): String {
        val state = uiState.value
        val input = localClipboardFlow.value ?: state.clipboardInput
        val result = ConcreteMathEngine.calculate(input)
        return PourExportCodec.buildDispatcherSummaryText(
            projectName = state.activeProject.name,
            input = input,
            result = result,
        )
    }

    fun exportLedgerCsv(): String = PourExportCodec.exportLedgerCsv(uiState.value.ledgerEntries)

    suspend fun exportBackupJson(): String {
        val envelope =
            SlabYardBackupEnvelope(
                exportedAtEpochMs = System.currentTimeMillis(),
                projects = repository.getAllProjectsSnapshot(),
                entries = repository.getAllEntriesSnapshot(),
                presets = repository.getAllPresetsSnapshot(),
            )
        return PourExportCodec.encodeBackupJson(envelope)
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            PourExportCodec.decodeBackupJson(rawJson)
                .onSuccess { envelope ->
                    runCatching {
                        val projectIds = envelope.projects.map { it.id }.toMutableSet()
                        envelope.projects.forEach { repository.upsertProject(it) }
                        envelope.entries.forEach { entry ->
                            if (projectIds.add(entry.projectId)) {
                                repository.upsertProject(
                                    PourProject(
                                        id = entry.projectId,
                                        name = "Imported Job",
                                        updatedAtEpochMs = entry.updatedAtEpochMs,
                                    ),
                                )
                            }
                            repository.saveLedgerEntry(entry.projectId, entry.input, entry.result, entry.id)
                        }
                        envelope.presets.forEach { repository.upsertSupplierPreset(it) }
                        snackbarFlow.value =
                            "Imported ${envelope.projects.size} projects and ${envelope.entries.size} pours."
                    }.onFailure { err ->
                        snackbarFlow.value = err.localizedMessage ?: "Failed to import backup."
                    }
                }
                .onFailure { err ->
                    snackbarFlow.value = err.localizedMessage ?: "Invalid backup JSON."
                }
        }
    }

    fun startOrAdvancePourTimer(minutes: Int = 45) {
        val endEpochMs = System.currentTimeMillis() + minutes * 60_000L
        val state = uiState.value
        val totalTrucks = state.calculation.truckSplits.size.coerceAtLeast(1)
        val currentTruck = state.preferences.pourTimerTruckIndex.coerceIn(1, totalTrucks)
        viewModelScope.launch {
            preferencesStore.savePourTimer(endEpochMs, currentTruck)
            PourTimerNotificationHelper.showPourTimerNotification(
                context = getApplication(),
                jobName = state.clipboardInput.name,
                orderYd3 = FeetInchParser.formatDecimal(state.calculation.orderCubicYards),
                truckIndex = currentTruck,
                totalTrucks = totalTrucks,
                minutesLeft = minutes,
            )
            snackbarFlow.value = "Pour timer started: ${minutes}m window (Truck $currentTruck/$totalTrucks)."
        }
    }

    fun stopPourTimer() {
        viewModelScope.launch {
            preferencesStore.savePourTimer(0L, 1)
            PourTimerNotificationHelper.cancelNotification(getApplication())
            snackbarFlow.value = "Pour timer completed."
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDynamicColor(enabled) }
    }

    fun setDarkThemeOverride(dark: Boolean?) {
        viewModelScope.launch { preferencesStore.setDarkThemeOverride(dark) }
    }

    fun saveLetterhead(
        companyName: String,
        companyLicense: String,
        bidTerms: String,
    ) {
        viewModelScope.launch {
            preferencesStore.saveLetterhead(companyName, companyLicense, bidTerms)
            snackbarFlow.value = "Saved company letterhead & terms."
        }
    }

    fun openPaywall() {
        savedStateHandle[KEY_PAYWALL_VISIBLE] = true
        paywallVisibleFlow.value = true
    }

    fun dismissPaywall() {
        savedStateHandle[KEY_PAYWALL_VISIBLE] = false
        paywallVisibleFlow.value = false
    }

    fun launchPurchase(
        activity: Activity,
        tier: ProPlanTier,
    ) {
        viewModelScope.launch {
            entitlementRepository.launchPurchase(activity, tier)
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            entitlementRepository.restorePurchases()
        }
    }

    fun setDebugPreviewPro(enabled: Boolean) {
        debugProOverrideFlow.value = enabled
        viewModelScope.launch {
            entitlementRepository.setDebugPreviewPro(enabled)
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (!uiState.value.entitlement.isPro) {
            paywallVisibleFlow.value = true
            return
        }
        viewModelScope.launch {
            cloudSyncRepository.signInWithGoogle(activity)
        }
    }

    fun signOut() {
        viewModelScope.launch { cloudSyncRepository.signOut() }
    }

    fun syncCloudBackup() {
        if (!uiState.value.entitlement.isPro) {
            paywallVisibleFlow.value = true
            return
        }
        viewModelScope.launch { cloudSyncRepository.syncBackupToCloud() }
    }

    fun restoreCloudBackup() {
        if (!uiState.value.entitlement.isPro) {
            paywallVisibleFlow.value = true
            return
        }
        viewModelScope.launch { cloudSyncRepository.restoreBackupFromCloud() }
    }

    fun clearSnackbar() {
        snackbarFlow.value = null
        entitlementRepository.clearStatusMessage()
    }

    companion object {
        private const val KEY_SELECTED_TAB = "selected_tab"
        private const val KEY_PAYWALL_VISIBLE = "paywall_visible"
    }
}
