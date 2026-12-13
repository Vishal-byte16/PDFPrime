package com.pdfprime.app

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.SeekBar
import android.view.View

object TextStyleDialog {

    fun show(
        context: Context,
        onResult: (Typeface, Int) -> Unit
    ) {
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
        }

        // Font picker
        val fonts = listOf("Default", "Bold", "Monospace", "Serif")
        val fontSpinner = Spinner(context)
        fontSpinner.adapter =
            ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, fonts)
        layout.addView(fontSpinner)

        // Color picker (simple RGB)
        val colorSeek = SeekBar(context).apply { max = 255 }
        layout.addView(colorSeek)

        AlertDialog.Builder(context)
            .setTitle("Text Style")
            .setView(layout)
            .setPositiveButton("Apply") { _, _ ->
                val typeface = when (fontSpinner.selectedItemPosition) {
                    1 -> Typeface.DEFAULT_BOLD
                    2 -> Typeface.MONOSPACE
                    3 -> Typeface.SERIF
                    else -> Typeface.DEFAULT
                }
                val color = Color.rgb(colorSeek.progress, 0, 0)
                onResult(typeface, color)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
