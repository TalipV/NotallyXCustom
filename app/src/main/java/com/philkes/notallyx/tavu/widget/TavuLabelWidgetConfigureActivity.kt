package com.philkes.notallyx.tavu.widget

import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.philkes.notallyx.NotallyXApplication
import com.philkes.notallyx.R
import com.philkes.notallyx.data.NotallyDatabase
import com.philkes.notallyx.presentation.viewmodel.preference.NotallyXPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** TAVU: picks the label of a [TavuLabelWidgetProvider] (when it is added, or later by tapping it). */
class TavuLabelWidgetConfigureActivity : ComponentActivity() {

    private val widgetId by lazy {
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED, resultIntent())
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        lifecycleScope.launch {
            val labels =
                withContext(Dispatchers.IO) {
                    NotallyDatabase.getDatabase(application).value?.getLabelDao()?.getArrayOfAll()
                } ?: emptyArray()
            if (labels.isEmpty()) {
                Toast.makeText(
                        this@TavuLabelWidgetConfigureActivity,
                        R.string.tavu_label_widget_no_labels,
                        Toast.LENGTH_LONG,
                    )
                    .show()
                finish()
                return@launch
            }
            showLabels(labels)
        }
    }

    private fun showLabels(labels: Array<String>) {
        val isNight =
            resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
        val theme =
            if (isNight) android.R.style.Theme_DeviceDefault_Dialog_Alert
            else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        AlertDialog.Builder(this, theme)
            .setTitle(R.string.tavu_label_widget_pick)
            .setItems(labels) { _, which -> onPicked(labels[which]) }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun onPicked(label: String) {
        TavuLabelWidgetProvider.setLabel(this, widgetId, label)
        val app = application as NotallyXApplication
        val locked = NotallyXPreferences.getInstance(app).isLockEnabled && app.locked.value
        TavuLabelWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId, locked)
        setResult(RESULT_OK, resultIntent())
        finish()
    }

    private fun resultIntent() =
        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
}
