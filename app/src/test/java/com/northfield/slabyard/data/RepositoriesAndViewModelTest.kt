package com.northfield.slabyard.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.northfield.slabyard.data.ai.FirebaseAiTakeoffRepository
import com.northfield.slabyard.data.billing.PlayBillingEntitlementRepository
import com.northfield.slabyard.data.local.SlabYardPreferencesDataStore
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.domain.model.ProPlanTier
import com.northfield.slabyard.ui.SlabYardViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RepositoriesAndViewModelTest {
    @Test
    fun offlineBillingPreviewTogglesProEntitlementCleanly() =
        runTest {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val store = SlabYardPreferencesDataStore(app)
            val repo = PlayBillingEntitlementRepository(app, store)

            assertFalse(repo.state.value.isPro)
            assertEquals(3, repo.state.value.products.size)
            assertEquals("$34.99/yr", repo.state.value.products[ProPlanTier.YEARLY]?.formattedPrice)

            repo.setDebugPreviewPro(true)
            assertTrue(repo.state.value.isPro)
            assertEquals("Pro Preview (Test)", repo.state.value.activePlanLabel)

            repo.setDebugPreviewPro(false)
            assertFalse(repo.state.value.isPro)
        }

    @Test
    fun aiTakeoffRepositoryProvidesDeterministicOfflineDraftWhenUnprovisioned() =
        runTest {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val aiRepo = FirebaseAiTakeoffRepository(app)
            val draft = aiRepo.parsePhotoToTakeoff(null)

            assertEquals(PourShape.MONOLITHIC_SLAB, draft.shape)
            assertTrue(draft.lengthFt > 0.0)
            assertTrue(draft.sourceLabel.contains("Offline"))
        }

    @Test
    fun viewModelUpdatesClipboardAndExportsDispatcherSummary() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = SlabYardViewModel(app)

        vm.selectShape(PourShape.SONOTUBE_PIER)
        vm.updateClipboard { it.copy(pierCount = 8, pierDiameterIn = 14.0) }
        val summary = vm.buildDispatcherSummaryText()

        assertTrue(summary.contains("SLABYARD CONCRETE DISPATCH ORDER"))
        assertTrue(summary.contains("Sonotube Pier"))
    }
}
