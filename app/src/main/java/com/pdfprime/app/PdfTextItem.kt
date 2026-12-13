package com.pdfprime.app

import android.graphics.Typeface

data class PdfTextItem(
    var text: String,
    var x: Float,
    var y: Float,
    var page: Int,
    var scale: Float,
    var color: Int,
    var typeface: Typeface,

    // ✅ ADD THIS
    var selected: Boolean = false
)