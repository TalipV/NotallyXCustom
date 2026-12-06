package com.philkes.notallyx.tavu.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.philkes.notallyx.NotallyXApplication
import com.philkes.notallyx.R
import com.philkes.notallyx.presentation.activity.main.MainActivity
import com.philkes.notallyx.presentation.viewmodel.preference.NotallyXPreferences
import com.philkes.notallyx.presentation.widget.WidgetProvider

/**
 * TAVU: a second widget that shows every note of one label, one below the other, each with its whole
 * text. Tapping a note opens it (through upstream's [WidgetProvider]).
 */
class TavuLabelWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val locked = isLocked(context)
        appWidgetIds.forEach { update(context, appWidgetManager, it, locked) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        preferences(context).edit().apply { appWidgetIds.forEach { remove(key(it)) } }.apply()
    }

    companion object {

        fun getLabel(context: Context, widgetId: Int): String? =
            preferences(context).getString(key(widgetId), null)

        fun setLabel(context: Context, widgetId: Int, label: String) {
            preferences(context).edit().putString(key(widgetId), label).apply()
        }

        /** Called by upstream's widget updates (notes changed, app locked or unlocked). */
        fun updateAll(context: Context, locked: Boolean) {
            val manager = AppWidgetManager.getInstance(context)
            val ids =
                manager.getAppWidgetIds(ComponentName(context, TavuLabelWidgetProvider::class.java))
            ids.forEach { update(context, manager, it, locked) }
        }

        fun update(context: Context, manager: AppWidgetManager, widgetId: Int, locked: Boolean) {
            if (locked) {
                manager.updateAppWidget(widgetId, lockedView(context))
                return
            }
            val label = getLabel(context, widgetId)
            val serviceIntent =
                Intent(context, TavuLabelWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    // one factory per widget
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
            val view =
                RemoteViews(context.packageName, R.layout.widget).apply {
                    setRemoteAdapter(R.id.ListView, serviceIntent)
                    setEmptyView(R.id.ListView, R.id.Empty)
                    setTextViewText(
                        R.id.Empty,
                        label?.let { context.getString(R.string.tavu_label_widget_empty, it) }
                            ?: context.getString(R.string.tavu_label_widget_pick),
                    )
                    setOnClickPendingIntent(R.id.Empty, configureIntent(context, widgetId))
                    // the notes' fill-in intents open them through upstream's widget provider
                    setPendingIntentTemplate(
                        R.id.ListView,
                        PendingIntent.getBroadcast(
                            context,
                            0,
                            Intent(context, WidgetProvider::class.java),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                        ),
                    )
                }
            manager.updateAppWidget(widgetId, view)
            manager.notifyAppWidgetViewDataChanged(widgetId, R.id.ListView)
        }

        private fun lockedView(context: Context) =
            RemoteViews(context.packageName, R.layout.widget_locked).apply {
                val open =
                    PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                setOnClickPendingIntent(R.id.Layout, open)
                setOnClickPendingIntent(R.id.Text, open)
                setTextViewCompoundDrawablesRelative(R.id.Text, 0, R.drawable.lock_big, 0, 0)
            }

        private fun configureIntent(context: Context, widgetId: Int): PendingIntent {
            val intent =
                Intent(context, TavuLabelWidgetConfigureActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
            return PendingIntent.getActivity(
                context,
                widgetId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun isLocked(context: Context): Boolean {
            val app = context.applicationContext as NotallyXApplication
            return NotallyXPreferences.getInstance(app).isLockEnabled && app.locked.value
        }

        private fun preferences(context: Context) =
            context.getSharedPreferences("tavu_label_widgets", Context.MODE_PRIVATE)

        private fun key(widgetId: Int) = "label:$widgetId"
    }
}
