package com.philkes.notallyx.presentation.view.note.action

import android.app.Dialog
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.annotation.ColorInt
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetBehavior.BottomSheetCallback
import com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_HIDDEN
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.philkes.notallyx.databinding.BottomSheetActionBinding
import com.philkes.notallyx.presentation.dp
import com.philkes.notallyx.presentation.getColorFromAttr
import com.philkes.notallyx.presentation.isLightColor
import com.philkes.notallyx.presentation.setControlsContrastColorForAllViews
import com.philkes.notallyx.presentation.setLightStatusAndNavBar

/** Helper to create [BottomSheetDialogFragment] to display actions. */
open class ActionBottomSheet(
    private val actions: Collection<Action>,
    @ColorInt private val color: Int? = null,
) : BottomSheetDialogFragment() {

    lateinit var layout: LinearLayout
    lateinit var inflater: LayoutInflater

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        this.inflater = inflater
        val scrollView =
            NestedScrollView(requireContext()).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                isFillViewport = true
            }
        layout =
            LinearLayout(context).apply {
                layoutParams =
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    )
                orientation = LinearLayout.VERTICAL
                setPadding(8.dp, 18.dp, 8.dp, 8.dp)
            }
        scrollView.addView(layout)
        // TAVU: actions marked as icon-only come first, in one row, without labels
        addTavuIconRow(actions.filter { it.tavuIconOnly })
        actions.filterNot { it.tavuIconOnly }.forEach { action ->
            if (action.showDividerAbove) {
                val divider =
                    View(context).apply {
                        layoutParams =
                            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                                .apply { setMargins(8.dp, 0, 8.dp, 8.dp) }
                        setBackgroundColor(
                            context.getColorFromAttr(
                                com.google.android.material.R.attr.colorOnSurfaceVariant
                            )
                        )
                    }
                layout.addView(divider)
            }
            val textView =
                BottomSheetActionBinding.inflate(inflater, layout, false).root.apply {
                    text = action.label ?: getString(action.labelResId!!)
                    val drawable =
                        action.drawableResId?.let { ContextCompat.getDrawable(context, it) }
                    setCompoundDrawablesWithIntrinsicBounds(drawable, null, null, null)
                    setOnClickListener {
                        if (action.callback(this@ActionBottomSheet)) {
                            dismiss()
                        }
                    }
                    isSelected = action.isSelected
                }
            layout.addView(textView)
        }

        color?.let {
            layout.apply {
                setBackgroundColor(it)
                setControlsContrastColorForAllViews(it, overwriteBackground = false)
            }
        }
        return scrollView
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog =
            BottomSheetDialog(
                    requireContext(),
                    com.philkes.notallyx.R.style.ThemeOverlay_App_BottomSheetDialog,
                )
                .apply {
                    window?.setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                    )
                }
        color?.let {
            dialog.window?.apply {
                navigationBarColor = it
                setLightStatusAndNavBar(it.isLightColor())
            }
        }
        dialog.setOnShowListener {
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)?.let {
                bottomSheet ->
                BottomSheetBehavior.from(bottomSheet).apply {
                    state = BottomSheetBehavior.STATE_EXPANDED
                    isHideable = true
                    // Disable dragging changes to allow nested scroll
                    setBottomSheetCallback(
                        object : BottomSheetCallback() {
                            override fun onStateChanged(bottomSheet: View, newState: Int) {
                                if (newState == BottomSheetBehavior.STATE_HIDDEN) {
                                    dismiss()
                                }
                            }

                            override fun onSlide(bottomSheet: View, slideOffset: Float) {}
                        }
                    )
                }
            }
        }
        return dialog
    }

    private fun addTavuIconRow(iconActions: List<Action>) {
        if (iconActions.isEmpty()) return
        val row =
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams =
                    LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        )
                        .apply { bottomMargin = 8.dp }
            }
        val background =
            TypedValue().also {
                requireContext()
                    .theme
                    .resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, it, true)
            }
        iconActions.forEach { action ->
            val label = action.label ?: getString(action.labelResId)
            val button =
                ImageButton(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 48.dp, 1f)
                    action.drawableResId?.let { setImageResource(it) }
                    contentDescription = label
                    TooltipCompat.setTooltipText(this, label)
                    setBackgroundResource(background.resourceId)
                    imageTintList =
                        ColorStateList.valueOf(
                            context.getColorFromAttr(
                                com.google.android.material.R.attr.colorOnSurface
                            )
                        )
                    isSelected = action.isSelected
                    setOnClickListener {
                        if (action.callback(this@ActionBottomSheet)) {
                            dismiss()
                        }
                    }
                }
            row.addView(button)
        }
        layout.addView(row)
    }

    fun hide() {
        (dialog as? BottomSheetDialog)?.behavior?.state = STATE_HIDDEN
    }

    override fun dismiss() {
        if (isAdded) {
            super.dismiss()
        }
    }
}

data class Action(
    val labelResId: Int,
    val drawableResId: Int? = null,
    val label: String? = null,
    val showDividerAbove: Boolean = false,
    val isSelected: Boolean = false,
    // TAVU: shown as an icon in the row at the top of the sheet
    val tavuIconOnly: Boolean = false,
    /**
     * On click callback.
     *
     * @returns whether or not the BottomSheet should be hidden
     */
    val callback: (actionBottomSheet: ActionBottomSheet) -> Boolean,
)
