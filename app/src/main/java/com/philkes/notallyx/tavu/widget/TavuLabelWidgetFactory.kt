package com.philkes.notallyx.tavu.widget

import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.philkes.notallyx.NotallyXApplication
import com.philkes.notallyx.R
import com.philkes.notallyx.data.NotallyDatabase
import com.philkes.notallyx.data.model.BaseNote
import com.philkes.notallyx.data.model.Folder
import com.philkes.notallyx.data.model.Type
import com.philkes.notallyx.presentation.viewmodel.preference.NotallyXPreferences
import com.philkes.notallyx.presentation.viewmodel.preference.displayBodySize
import com.philkes.notallyx.presentation.viewmodel.preference.displayTitleSize
import com.philkes.notallyx.presentation.widget.WidgetProvider
import com.philkes.notallyx.presentation.widget.WidgetProvider.Companion.extractWidgetColors
import kotlinx.coroutines.runBlocking

/**
 * TAVU: the label as a header, then every note of the label (pinned first, newest first), each with
 * its whole text; lists show their items as lines with ☐ / ☑.
 */
class TavuLabelWidgetFactory(
    private val app: NotallyXApplication,
    private val widgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {

    private val preferences = NotallyXPreferences.getInstance(app)
    private var label: String? = null
    private var notes: List<BaseNote> = emptyList()

    override fun onCreate() {}

    override fun onDestroy() {}

    override fun onDataSetChanged() {
        val current = TavuLabelWidgetProvider.getLabel(app, widgetId)
        label = current
        val dao = NotallyDatabase.getDatabase(app).value?.getBaseNoteDao()
        notes =
            if (current == null || dao == null) emptyList()
            else
                runBlocking { dao.getListByLabel(current) }
                    .filter { it.folder == Folder.NOTES }
                    .sortedWith(
                        compareByDescending<BaseNote> { it.pinned }.thenByDescending { it.timestamp }
                    )
    }

    // empty while there are no notes, so the widget shows its "no notes" text
    override fun getCount(): Int = if (notes.isEmpty()) 0 else notes.size + 1

    override fun getViewAt(position: Int): RemoteViews =
        if (position == 0) headerView() else noteView(notes[position - 1])

    private fun headerView(): RemoteViews =
        RemoteViews(app.packageName, R.layout.widget_list_header).apply {
            setTextViewTextSize(
                R.id.Title,
                TypedValue.COMPLEX_UNIT_SP,
                preferences.textSizeNoteEditor.value.displayTitleSize,
            )
            setTextViewText(R.id.Title, label.orEmpty())
            setViewVisibility(R.id.ChangeNote, View.GONE)
            val (background, text) = app.extractWidgetColors(BaseNote.COLOR_DEFAULT, preferences)
            setInt(R.id.LinearLayout, "setBackgroundColor", background)
            setInt(R.id.Title, "setTextColor", text)
        }

    private fun noteView(note: BaseNote): RemoteViews =
        RemoteViews(app.packageName, R.layout.widget_note).apply {
            val textSize = preferences.textSizeNoteEditor.value
            setTextViewTextSize(R.id.Title, TypedValue.COMPLEX_UNIT_SP, textSize.displayTitleSize)
            setTextViewText(R.id.Title, note.title)
            setViewVisibility(R.id.Title, if (note.title.isEmpty()) View.GONE else View.VISIBLE)

            val body = bodyOf(note)
            setTextViewTextSize(R.id.Note, TypedValue.COMPLEX_UNIT_SP, textSize.displayBodySize)
            setTextViewText(R.id.Note, body)
            setViewVisibility(R.id.Note, if (body.isEmpty()) View.GONE else View.VISIBLE)

            setViewVisibility(R.id.ChangeNote, View.GONE)
            setOnClickFillInIntent(
                R.id.LinearLayout,
                WidgetProvider.getWidgetOpenNoteIntent(note.type, note.id),
            )

            val (background, text) = app.extractWidgetColors(note.color, preferences)
            setInt(R.id.LinearLayout, "setBackgroundColor", background)
            setInt(R.id.Title, "setTextColor", text)
            setInt(R.id.Note, "setTextColor", text)
        }

    private fun bodyOf(note: BaseNote): String =
        when (note.type) {
            Type.NOTE -> note.body
            Type.LIST ->
                note.items.joinToString("\n") { item ->
                    val indent = if (item.isChild) "    " else ""
                    val box = if (item.checked) "☑" else "☐"
                    "$indent$box ${item.body}"
                }
        }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount() = 2

    override fun getItemId(position: Int) = position.toLong()

    override fun hasStableIds() = false
}
