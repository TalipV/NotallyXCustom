package com.philkes.notallyx.presentation.view.note.action

import androidx.annotation.ColorInt
import com.philkes.notallyx.data.model.Folder
import com.philkes.notallyx.presentation.activity.note.NoteActionHandler
import com.philkes.notallyx.presentation.viewmodel.edit.NoteModel
import com.philkes.notallyx.presentation.viewmodel.preference.EditAction

/** BottomSheet inside list-note for all common note actions. */
class MoreNoteBottomSheet(
    model: NoteModel,
    @ColorInt color: Int?,
    actionHandler: NoteActionHandler,
    topActions: Collection<EditAction> = listOf(),
    bottomAction: EditAction? = null,
) : ActionBottomSheet(createActions(model, actionHandler, topActions, bottomAction), color) {

    companion object {
        const val TAG = "MoreNoteBottomSheet"

        // TAVU: shown as icons in one row at the top (from "Labels" to "Archive", without
        // "Duplicate" and "Export")
        private val TAVU_ICON_ACTIONS =
            setOf(
                EditAction.LABELS,
                EditAction.CHANGE_COLOR,
                EditAction.SHARE,
                EditAction.DELETE,
                EditAction.ARCHIVE,
            )

        internal fun createActions(
            model: NoteModel,
            actionHandler: NoteActionHandler,
            topActions: Collection<EditAction>,
            bottomAction: EditAction? = null,
        ): List<Action> {
            val allPossibleActions = EditAction.entries

            val actionsInBottomSheet = allPossibleActions.filter {
                it !in topActions &&
                    it != bottomAction &&
                    (it != EditAction.RESTORE || model.folder == Folder.DELETED)
            }

            return actionsInBottomSheet.map { editAction ->
                val (title, icon) =
                    editAction.getTitleAndIcon(
                        model.pinned,
                        model.viewMode.value,
                        model.folder,
                        model.type,
                        model.isPinnedToStatus,
                    )
                Action(title, icon, tavuIconOnly = editAction in TAVU_ICON_ACTIONS) { _ ->
                    actionHandler.handleAction(editAction)
                    true
                }
            }
        }
    }
}
