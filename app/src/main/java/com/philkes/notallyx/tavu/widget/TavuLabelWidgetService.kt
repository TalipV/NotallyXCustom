package com.philkes.notallyx.tavu.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.widget.RemoteViewsService
import com.philkes.notallyx.NotallyXApplication

/** TAVU: the notes of a [TavuLabelWidgetProvider]. */
class TavuLabelWidgetService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
        return TavuLabelWidgetFactory(application as NotallyXApplication, widgetId)
    }
}
