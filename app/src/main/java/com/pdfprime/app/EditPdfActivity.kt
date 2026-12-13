package com.pdfprime.app

import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.Color
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.pdfprime.app.databinding.ActivityEditPdfBinding
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.rendering.PDFRenderer
import java.io.File
import java.io.FileOutputStream

class EditPdfActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditPdfBinding
    private var document: PDDocument? = null
    private var sourcePdfFile: File? = null
    private var pendingSaveFile: File? = null

    private val createPdfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = pendingSaveFile
        if (uri != null && file != null) {
            try {
                contentResolver.openOutputStream(uri)?.use { output -> file.inputStream().use { it.copyTo(output) } }
                    ?: throw IllegalStateException("Could not open destination")
                Toast.makeText(this, "PDF exported successfully", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingSaveFile?.delete()
        pendingSaveFile = null
    }

    private val pages = mutableListOf<Bitmap>()
    private val pageOverlays = mutableListOf<FrameLayout>()
    private val textItems = mutableListOf<PdfTextItem>()

    private var currentPage = 0
    private var selectedText: PdfTextItem? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        PDFBoxResourceLoader.init(applicationContext)
        binding = ActivityEditPdfBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val uri = intent.data ?: return finish()

        binding.loadingOverlay.visibility = View.VISIBLE
        binding.textEditBar.visibility = View.GONE

        // Prevent page swipe while editing text
        binding.pdfViewPager.isUserInputEnabled = true

        binding.pdfViewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    currentPage = position
                    deselectText()
                    refreshTextOverlay()
                }
            }
        )

        // Tap empty area → deselect
        binding.pdfContainer.setOnClickListener {
            deselectText()
        }

        Thread {
            try {
                val file = copyPdfToCache(uri)
                sourcePdfFile = file
                document = PDDocument.load(file).apply {
                    if (isEncrypted) setAllSecurityToBeRemoved(true)
                }

                renderPages()

                runOnUiThread {
                    createPageOverlays()
                    binding.pdfViewPager.adapter =
                        PdfPageAdapter(pages, pageOverlays)

                    setupToolbar()
                    binding.loadingOverlay.visibility = View.GONE
                }

            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Failed to open PDF", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }.start()
    }

    // ---------------- PDF ----------------

    private fun renderPages() {
        val renderer = PDFRenderer(document)
        pages.clear()
        for (i in 0 until document!!.numberOfPages) {
            pages.add(renderer.renderImageWithDPI(i, 120f))
        }
    }

    private fun createPageOverlays() {
        pageOverlays.clear()
        repeat(pages.size) {
            pageOverlays.add(FrameLayout(this))
        }
    }

    // ---------------- TOOLBAR ----------------

    private fun setupToolbar() {

        binding.btnText.setOnClickListener { showAddTextDialog() }
        binding.btnSave.setOnClickListener { savePdf() }

        // ---- TEXT EDIT BAR ----

        binding.btnTextPlus.setOnClickListener {
            selectedText?.let {
                it.scale = (it.scale + 0.1f).coerceAtMost(2.5f)
                refreshTextOverlay()
            }
        }

        binding.btnTextMinus.setOnClickListener {
            selectedText?.let {
                it.scale = (it.scale - 0.1f).coerceAtLeast(0.5f)
                refreshTextOverlay()
            }
        }

        binding.btnTextColor.setOnClickListener { showColorPicker() }
        binding.btnTextFont.setOnClickListener { showFontPicker() }

        // These tools are not implemented in this version. Hide them rather than
        // presenting controls that silently do nothing.
        binding.btnHighlight.visibility = View.GONE
        binding.btnDraw.visibility = View.GONE
        binding.btnImage.visibility = View.GONE
        binding.btnUndo.visibility = View.GONE
        binding.btnDelete.setOnClickListener {
            selectedText?.let { item ->
                textItems.remove(item)
                selectedText = null
                binding.textEditBar.visibility = View.GONE
                refreshTextOverlay()
            } ?: Toast.makeText(this, "Select a text item first", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------------- TEXT ----------------

    private fun showAddTextDialog() {
        val input = EditText(this)

        AlertDialog.Builder(this)
            .setTitle("Add Text")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                if (input.text.isNotBlank()) {

                    deselectText()

                    val item = PdfTextItem(
                        text = input.text.toString(),
                        x = 120f,
                        y = 200f,
                        page = currentPage,
                        scale = 1f,
                        color = android.graphics.Color.BLACK,
                        typeface = Typeface.DEFAULT_BOLD,
                        selected = true
                    )

                    textItems.add(item)
                    selectedText = item
                    binding.textEditBar.visibility = View.VISIBLE
                    refreshTextOverlay()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addTextView(item: PdfTextItem) {
        val view = DraggableResizableTextView(this, item) { selected ->
            textItems.forEach { it.selected = false }
            selected.selected = true
            selectedText = selected
            binding.textEditBar.visibility = View.VISIBLE
        }

        view.attachViewPager(binding.pdfViewPager)
        pageOverlays[item.page].addView(view)
    }

    private fun refreshTextOverlay() {
        pageOverlays.forEach { it.removeAllViews() }

        textItems
            .filter { it.page == currentPage }
            .forEach { addTextView(it) }
    }

    private fun deselectText() {
        textItems.forEach { it.selected = false }
        selectedText = null
        binding.textEditBar.visibility = View.GONE
        refreshTextOverlay()
    }

    // ---------------- COLOR & FONT ----------------

    private fun showColorPicker() {
        val colors = arrayOf("Black", "Red", "Blue", "Green")
        val values = arrayOf(
            android.graphics.Color.BLACK,
            android.graphics.Color.RED,
            android.graphics.Color.BLUE,
            android.graphics.Color.GREEN
        )

        AlertDialog.Builder(this)
            .setTitle("Text Color")
            .setItems(colors) { _, index ->
                selectedText?.color = values[index]
                refreshTextOverlay()
            }
            .show()
    }

    private fun showFontPicker() {
        val fonts = arrayOf("Default", "Bold", "Monospace")

        AlertDialog.Builder(this)
            .setTitle("Font")
            .setItems(fonts) { _, index ->
                selectedText?.typeface = when (index) {
                    1 -> Typeface.DEFAULT_BOLD
                    2 -> Typeface.MONOSPACE
                    else -> Typeface.DEFAULT
                }
                refreshTextOverlay()
            }
            .show()
    }

    // ---------------- SAVE ----------------

    private fun savePdf() {
        val sourceFile = sourcePdfFile ?: return
        try {
            val output = File(cacheDir, "PDFPrime_edited_${System.currentTimeMillis()}.pdf")
            PDDocument.load(sourceFile).use { outputDocument ->
                textItems.forEach { item ->
                    if (item.page !in 0 until outputDocument.numberOfPages) return@forEach
                    val page = outputDocument.getPage(item.page)
                    val bitmap = pages[item.page]
                    val pageWidth = page.mediaBox.width
                    val pageHeight = page.mediaBox.height
                    val scaleX = pageWidth / bitmap.width.toFloat()
                    val scaleY = pageHeight / bitmap.height.toFloat()
                    val fontSize = 18f * item.scale * scaleY
                    val x = item.x * scaleX
                    // TextView position is its top edge; PDF text uses a baseline from bottom.
                    val y = pageHeight - ((item.y + 22f * item.scale) * scaleY)
                    val font = when (item.typeface) {
                        Typeface.MONOSPACE -> PDType1Font.COURIER
                        Typeface.SERIF -> PDType1Font.TIMES_ROMAN
                        Typeface.DEFAULT -> PDType1Font.HELVETICA
                        else -> PDType1Font.HELVETICA_BOLD
                    }
                    PDPageContentStream(
                        outputDocument, page,
                        PDPageContentStream.AppendMode.APPEND, true, true
                    ).use { stream ->
                        stream.setNonStrokingColor(
                            Color.red(item.color), Color.green(item.color), Color.blue(item.color)
                        )
                        stream.beginText()
                        stream.setFont(font, fontSize.coerceIn(4f, 96f))
                        stream.newLineAtOffset(x.coerceAtLeast(0f), y.coerceIn(0f, pageHeight))
                        // Standard PDF Type-1 fonts support WinAnsi, not arbitrary Unicode.
                        val safeText = item.text.map { if (it.code in 32..255) it else '?' }.joinToString("")
                        stream.showText(safeText)
                        stream.endText()
                    }
                }
                outputDocument.save(output)
            }
            pendingSaveFile = output
            createPdfLauncher.launch("PDFPrime_edited.pdf")
        } catch (e: Exception) {
            Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // ---------------- UTILS ----------------

    private fun copyPdfToCache(uri: Uri): File {
        val file = File(cacheDir, "temp.pdf")
        contentResolver.openInputStream(uri)!!.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }
        return file
    }

    override fun onDestroy() {
        super.onDestroy()
        document?.close()
        pages.forEach { it.recycle() }
        pages.clear()
    }
}