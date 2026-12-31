package org.tasks.dialogs

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.fragment.app.DialogFragment
import com.google.android.material.color.MaterialColors
import dagger.hilt.android.AndroidEntryPoint
import org.tasks.R
import org.tasks.themes.LauncherIcons
import org.tasks.themes.LauncherIcons.Drawing
import javax.inject.Inject

/**
 * Launcher icons as pictures. A single-colour drawing opens the same picker once more with that
 * drawing in every colour.
 */
@AndroidEntryPoint
class LauncherIconPicker : DialogFragment() {

    @Inject lateinit var dialogBuilder: DialogBuilder

    private class Cell(
        @DrawableRes val icon: Int,
        val description: String,
        val label: String?,
        val selected: Boolean,
        val onClick: () -> Unit,
    )

    private val requestKey: String
        get() = requireArguments().getString(EXTRA_REQUEST_KEY)!!

    private val selectedIndex: Int
        get() = requireArguments().getInt(EXTRA_SELECTED)

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val grid = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        val drawing = requireArguments().getString(EXTRA_DRAWING)?.let { Drawing.valueOf(it) }
        if (drawing == null) {
            addAllIcons(grid)
        } else {
            addCells(
                grid,
                LauncherIcons.all.indices
                    .filter { LauncherIcons.all[it].drawing == drawing }
                    .map { index ->
                        val name = getString(LauncherIcons.all[index].color)
                        iconCell(index, description = name, label = name)
                    },
                columns = LABEL_COLUMNS,
            )
        }
        return dialogBuilder
            .newDialog(drawing?.label ?: R.string.p4_icon_title)
            .setView(ScrollView(requireContext()).apply { addView(grid) })
            .setNegativeButton(R.string.cancel, null)
            .create()
    }

    private fun addAllIcons(grid: LinearLayout) {
        val selected = LauncherIcons.get(selectedIndex)
        addHeader(grid, R.string.p4_icon_group_mono)
        addCells(
            grid,
            Drawing.entries.map { drawing ->
                val isSelected = selected.drawing == drawing
                val name = getString(drawing.label)
                Cell(
                    icon = if (isSelected) {
                        selected.icon
                    } else {
                        LauncherIcons.all.first {
                            it.drawing == drawing && it.color == R.string.p4_icon_color_white
                        }.icon
                    },
                    description = name,
                    label = name,
                    selected = isSelected,
                ) {
                    val fragmentManager = parentFragmentManager
                    dismiss()
                    newLauncherIconPicker(requestKey, selectedIndex, drawing)
                        .show(fragmentManager, FRAG_TAG_COLORS)
                }
            },
            columns = LABEL_COLUMNS,
        )
        addHeader(grid, R.string.p4_icon_group_color)
        addCells(
            grid,
            LauncherIcons.all.indices
                .filter { LauncherIcons.all[it].drawing == null }
                .map { iconCell(it, description = getString(R.string.p4_icon_number, it + 1), label = null) },
            columns = COLUMNS,
        )
    }

    private fun iconCell(index: Int, description: String, label: String?) = Cell(
        icon = LauncherIcons.all[index].icon,
        description = description,
        label = label,
        selected = LauncherIcons.all[index] === LauncherIcons.get(selectedIndex),
    ) {
        parentFragmentManager.setFragmentResult(requestKey, bundleOf(EXTRA_SELECTED to index))
        dismiss()
    }

    private fun addHeader(grid: LinearLayout, text: Int) {
        grid.addView(TextView(requireContext()).apply {
            setText(text)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(MaterialColors.getColor(context, androidx.appcompat.R.attr.colorPrimary, Color.GRAY))
            setPadding(dp(8), dp(12), dp(8), dp(4))
            ViewCompat.setAccessibilityHeading(this, true)
        })
    }

    private fun addCells(grid: LinearLayout, cells: List<Cell>, columns: Int) {
        cells.chunked(columns).forEach { rowCells ->
            val row = LinearLayout(requireContext())
            rowCells.forEach {
                row.addView(cellView(it), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            }
            repeat(columns - rowCells.size) {
                row.addView(View(requireContext()), LinearLayout.LayoutParams(0, 0, 1f))
            }
            grid.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
    }

    private fun cellView(cell: Cell) = LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(4), dp(8), dp(4), dp(2))
        contentDescription = cell.description
        isSelected = cell.selected
        val ripple = TypedValue()
        if (context.theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)) {
            setBackgroundResource(ripple.resourceId)
        }
        addView(
            ImageView(context).apply {
                setImageResource(cell.icon)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams(dp(48), dp(48)),
        )
        cell.label?.let { text ->
            addView(
                TextView(context).apply {
                    setText(text)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    gravity = Gravity.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT),
            )
        }
        addView(
            RadioButton(context).apply {
                isChecked = cell.selected
                isClickable = false
                isFocusable = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            },
            LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT),
        )
        setOnClickListener { cell.onClick() }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_SELECTED = "extra_selected"
        private const val EXTRA_REQUEST_KEY = "extra_request_key"
        private const val EXTRA_DRAWING = "extra_drawing"
        private const val FRAG_TAG_COLORS = "frag_tag_launcher_icon_colors"
        private const val LABEL_COLUMNS = 3
        private const val COLUMNS = 5

        fun newLauncherIconPicker(
            requestKey: String,
            selected: Int,
            drawing: Drawing? = null,
        ) = LauncherIconPicker().apply {
            arguments = bundleOf(
                EXTRA_REQUEST_KEY to requestKey,
                EXTRA_SELECTED to selected,
                EXTRA_DRAWING to drawing?.name,
            )
        }
    }
}
