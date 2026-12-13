package com.pdfprime.app

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.rendering.PDFRenderer
import java.io.File
import kotlin.concurrent.thread

/**
 * Image-based PDF optimization. This reduces embedded page-image size, but rasterizes
 * text/vector content. The UI explicitly warns users about this trade-off.
 */
class CompressActivity : AppCompatActivity() {
    private var selectedUri: Uri? = null
    private lateinit var txtOriginalSize: TextView
    private lateinit var txtTargetSize: TextView
    private lateinit var txtCompressionLevel: TextView
    private lateinit var txtStatus: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var btnCompress: Button
    private var originalSizeBytes = 0L
    private var sourceFile: File? = null
    private var quality = 65

    private val pickPdfLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                selectedUri = uri
                try {
                    val copy = File(cacheDir, "pdfprime_compress_source.pdf")
                    contentResolver.openInputStream(uri)?.use { input ->
                        copy.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Cannot read selected PDF")
                    sourceFile = copy
                    originalSizeBytes = copy.length()
                    txtOriginalSize.text = "Original Size: ${formatSize(originalSizeBytes)}"
                    txtStatus.text = "PDF selected. Choose quality and optimize."
                } catch (e: Exception) {
                    selectedUri = null
                    txtStatus.text = "Could not read PDF: ${e.message}"
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        setContentView(R.layout.activity_compress)

        txtOriginalSize = findViewById(R.id.txtOriginalSize)
        txtTargetSize = findViewById(R.id.txtTargetSize)
        txtCompressionLevel = findViewById(R.id.txtCompressionLevel)
        txtStatus = findViewById(R.id.txtCompressStatus)
        seekBar = findViewById(R.id.sizeSeekBar)
        btnCompress = findViewById(R.id.btnCompressNow)

        findViewById<Button>(R.id.btnSelectCompressPdf).setOnClickListener {
            pickPdfLauncher.launch(arrayOf("application/pdf"))
        }
        seekBar.max = 65
        seekBar.progress = 40 // 35 + 40 = 75% JPEG quality
        updateQuality(seekBar.progress)
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) =
                updateQuality(progress)
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        btnCompress.setOnClickListener {
            val file = sourceFile
            if (file == null || !file.exists()) {
                Toast.makeText(this, "Select a PDF first", Toast.LENGTH_SHORT).show()
            } else optimizePdf(file)
        }
    }

    private fun updateQuality(progress: Int) {
        quality = (35 + progress).coerceIn(35, 100)
        txtTargetSize.text = "JPEG quality: $quality% (lower = smaller file)"
        txtCompressionLevel.text = when {
            quality <= 55 -> "Compression: Strong (lower image quality)"
            quality <= 75 -> "Compression: Balanced"
            else -> "Compression: Light (better image quality)"
        }
    }

    private fun optimizePdf(input: File) {
        btnCompress.isEnabled = false
        txtStatus.text = "Optimizing pages… Please keep the app open."
        val chosenQuality = quality
        thread {
            var output: File? = null
            try {
                PDDocument.load(input).use { source ->
                    val renderer = PDFRenderer(source)
                    PDDocument().use { optimized ->
                        for (index in 0 until source.numberOfPages) {
                            val originalPage = source.getPage(index)
                            val bitmap = renderer.renderImageWithDPI(index, 110f)
                            try {
                                val page = PDPage(originalPage.mediaBox)
                                optimized.addPage(page)
                                val image = JPEGFactory.createFromImage(
                                    optimized, bitmap, chosenQuality / 100f
                                )
                                PDPageContentStream(optimized, page).use { stream ->
                                    stream.drawImage(
                                        image, 0f, 0f,
                                        originalPage.mediaBox.width,
                                        originalPage.mediaBox.height
                                    )
                                }
                            } finally {
                                bitmap.recycle()
                            }
                        }
                        output = File(
                            getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir,
                            "PDFPrime_optimized_${System.currentTimeMillis()}.pdf"
                        )
                        optimized.save(output)
                    }
                }
                val result = output
                runOnUiThread {
                    btnCompress.isEnabled = true
                    if (result != null) {
                        val saved = result.length()
                        val change = if (originalSizeBytes > 0)
                            (100.0 * (originalSizeBytes - saved) / originalSizeBytes)
                        else 0.0
                        txtStatus.text = if (saved < originalSizeBytes) {
                            "Optimized PDF saved.\nOriginal: ${formatSize(originalSizeBytes)}\nNew: ${formatSize(saved)}\nReduction: ${"%.1f".format(change)}%\n${result.absolutePath}"
                        } else {
                            "Optimized PDF saved, but it is not smaller.\nOriginal: ${formatSize(originalSizeBytes)}\nNew: ${formatSize(saved)}\nTry a lower quality setting.\n${result.absolutePath}"
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btnCompress.isEnabled = true
                    txtStatus.text = "Optimization failed: ${e.message}"
                }
            }
        }
    }

    private fun formatSize(bytes: Long): String =
        if (bytes < 1024 * 1024) "${"%.0f".format(bytes / 1024.0)} KB"
        else "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
}
