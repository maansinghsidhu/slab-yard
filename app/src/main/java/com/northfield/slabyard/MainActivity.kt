package com.northfield.slabyard

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.northfield.slabyard.domain.model.AppTab
import com.northfield.slabyard.domain.model.PourShape
import com.northfield.slabyard.ui.SlabYardApp
import com.northfield.slabyard.ui.SlabYardViewModel
import com.northfield.slabyard.widget.PourTimerNotificationHelper

class MainActivity : ComponentActivity() {
    private val viewModel: SlabYardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PourTimerNotificationHelper.ensureChannel(this)
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }
        setContent {
            SlabYardApp(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(PourTimerNotificationHelper.EXTRA_START_POUR_TIMER, false)) {
            viewModel.startOrAdvancePourTimer()
        }
        intent.getStringExtra(PourTimerNotificationHelper.EXTRA_OPEN_SHAPE)?.let { shapeName ->
            PourShape.entries.firstOrNull { it.name == shapeName }?.let { shape ->
                viewModel.selectShape(shape)
            }
        }
        intent.getStringExtra(PourTimerNotificationHelper.EXTRA_OPEN_TAB)?.let { tabName ->
            AppTab.entries.firstOrNull { it.name == tabName }?.let { tab ->
                viewModel.selectTab(tab)
            }
        }
    }
}
