package com.northfield.slabyard.widget

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.northfield.slabyard.MainActivity
import com.northfield.slabyard.R
import com.northfield.slabyard.data.local.SlabYardPreferencesDataStore
import com.northfield.slabyard.domain.engine.ConcreteMathEngine
import com.northfield.slabyard.domain.engine.FeetInchParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object PourTimerNotificationHelper {
    const val CHANNEL_ID = "slabyard_pour_timer"
    const val NOTIFICATION_ID = 4401
    const val EXTRA_START_POUR_TIMER = "com.northfield.slabyard.START_POUR_TIMER"
    const val EXTRA_OPEN_SHAPE = "com.northfield.slabyard.OPEN_SHAPE"
    const val EXTRA_OPEN_TAB = "com.northfield.slabyard.OPEN_TAB"
    const val ACTION_ADD_15M = "com.northfield.slabyard.ACTION_ADD_15M"
    const val ACTION_NEXT_TRUCK = "com.northfield.slabyard.ACTION_NEXT_TRUCK"
    const val ACTION_COMPLETE_POUR = "com.northfield.slabyard.ACTION_COMPLETE_POUR"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_pour_timer),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_pour_timer_desc)
            }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun showPourTimerNotification(
        context: Context,
        jobName: String,
        orderYd3: String,
        truckIndex: Int,
        totalTrucks: Int,
        minutesLeft: Int,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val openIntent =
            PendingIntent.getActivity(
                context,
                10,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_START_POUR_TIMER, true)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val add15Intent = actionPendingIntent(context, ACTION_ADD_15M, 11)
        val nextTruckIntent = actionPendingIntent(context, ACTION_NEXT_TRUCK, 12)
        val completeIntent = actionPendingIntent(context, ACTION_COMPLETE_POUR, 13)

        val notification =
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shortcut_slab)
                .setContentTitle(context.getString(R.string.notify_pour_timer_title_fmt, jobName, orderYd3))
                .setContentText(
                    context.getString(
                        R.string.notify_pour_timer_text_fmt,
                        truckIndex,
                        totalTrucks,
                        minutesLeft,
                    ),
                )
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setContentIntent(openIntent)
                .addAction(0, context.getString(R.string.notify_action_add_15m), add15Intent)
                .addAction(0, context.getString(R.string.notify_action_next_truck), nextTruckIntent)
                .addAction(0, context.getString(R.string.notify_action_finish), completeIntent)
                .build()

        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            }
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; timer remains active in-app.
        }
    }

    fun cancelNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, PourTimerActionReceiver::class.java).apply {
                this.action = action
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}

class PourTimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent?,
    ) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        val store = SlabYardPreferencesDataStore(context)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = store.getSnapshot()
                val calc = ConcreteMathEngine.calculate(prefs.activeClipboardInput)
                val orderYd3 = FeetInchParser.formatDecimal(calc.orderCubicYards)
                val totalTrucks = calc.truckSplits.size.coerceAtLeast(1)
                when (action) {
                    PourTimerNotificationHelper.ACTION_ADD_15M -> {
                        val base = maxOf(System.currentTimeMillis(), prefs.pourTimerEndEpochMs)
                        val nextEnd = base + 15 * 60_000L
                        store.savePourTimer(nextEnd, prefs.pourTimerTruckIndex)
                        val mins = ((nextEnd - System.currentTimeMillis()) / 60_000L).toInt().coerceAtLeast(1)
                        PourTimerNotificationHelper.showPourTimerNotification(
                            context = context,
                            jobName = prefs.activeClipboardInput.name,
                            orderYd3 = orderYd3,
                            truckIndex = prefs.pourTimerTruckIndex.coerceIn(1, totalTrucks),
                            totalTrucks = totalTrucks,
                            minutesLeft = mins,
                        )
                    }
                    PourTimerNotificationHelper.ACTION_NEXT_TRUCK -> {
                        val nextEnd = System.currentTimeMillis() + 45 * 60_000L
                        val nextTruck = (prefs.pourTimerTruckIndex + 1).coerceAtMost(totalTrucks)
                        store.savePourTimer(nextEnd, nextTruck)
                        PourTimerNotificationHelper.showPourTimerNotification(
                            context = context,
                            jobName = prefs.activeClipboardInput.name,
                            orderYd3 = orderYd3,
                            truckIndex = nextTruck,
                            totalTrucks = totalTrucks,
                            minutesLeft = 45,
                        )
                    }
                    PourTimerNotificationHelper.ACTION_COMPLETE_POUR -> {
                        store.savePourTimer(0L, 1)
                        PourTimerNotificationHelper.cancelNotification(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
