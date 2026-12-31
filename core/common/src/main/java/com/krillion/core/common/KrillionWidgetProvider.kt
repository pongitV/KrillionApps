package com.krillion.core.common

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Processa leituras de banco e consultas ao sistema fora da thread de interface. */
abstract class KrillionWidgetProvider(
    private val mode: String,
    private val render: suspend (Context, AppWidgetManager, Int, KrillionWidgetConfig, Bundle?) -> Unit,
) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refresh(context, manager, ids, null)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        refresh(context, manager, intArrayOf(id), options)
    }

    private fun refresh(context: Context, manager: AppWidgetManager, ids: IntArray, options: Bundle?) {
        val pending = goAsync()
        val app = context.applicationContext
        enqueue {
            try {
                for (id in ids) {
                    val config = KrillionWidgetConfigStore.get(app, id, defaultMode = mode)
                    render(app, manager, id, config, options)
                }
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        private val worker = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val renderLock = Mutex()

        fun enqueue(block: suspend () -> Unit) {
            worker.launch {
                try {
                    renderLock.withLock { block() }
                } catch (failure: Exception) {
                    android.util.Log.e("KrillionWidget", "Widget update failed", failure)
                }
            }
        }
    }
}
