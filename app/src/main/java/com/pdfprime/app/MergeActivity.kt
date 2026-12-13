package com.pdfprime.app

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import java.io.File

class MergeActivity : AppCompatActivity() {

    private val selectedUris = mutableListOf<Uri>()
    private lateinit var txtStatus: TextView
    private lateinit var recycler: RecyclerView
    private lateinit var pdfAdapter: PdfFileAdapter

    private val pickPdfLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isNotEmpty()) {
                selectedUris.clear()
                uris.forEach { uri ->
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) { }
                    selectedUris.add(uri)
                }
                pdfAdapter.notifyDataSetChanged()
                txtStatus.text = "Selected ${selectedUris.size} PDF files. Drag to reorder."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        setContentView(R.layout.activity_merge)

        val btnSelect: Button = findViewById(R.id.btnSelectPdf)
        val btnMerge: Button = findViewById(R.id.btnMergeNow)
        txtStatus = findViewById(R.id.txtStatus)

        recycler = findViewById(R.id.recyclerFiles)
        recycler.layoutManager = LinearLayoutManager(this)

        // Adapter
        pdfAdapter = PdfFileAdapter(selectedUris, contentResolver)
        recycler.adapter = pdfAdapter

        // Attach drag helper
        val callback = DragItemTouchHelper(pdfAdapter)
        ItemTouchHelper(callback).attachToRecyclerView(recycler)

        btnSelect.setOnClickListener {
            pickPdfLauncher.launch(arrayOf("application/pdf"))
        }

        btnMerge.setOnClickListener {
            if (selectedUris.size < 2) {
                Toast.makeText(this, "Select at least 2 PDFs", Toast.LENGTH_SHORT).show()
            } else {
                mergePdfs()
            }
        }
    }

    private fun mergePdfs() {
        val tempDir = File(cacheDir, "pdf_temp_${System.currentTimeMillis()}")
        try {
            tempDir.mkdirs()
            val merger = PDFMergerUtility()
            selectedUris.forEachIndexed { index, uri ->
                val tempFile = File(tempDir, "input_$index.pdf")
                contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IllegalStateException("Could not read PDF ${index + 1}")
                if (tempFile.length() == 0L) throw IllegalArgumentException("PDF ${index + 1} is empty")
                merger.addSource(tempFile)
            }

            val outputDir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir
            val outputFile = File(outputDir, "PDFPrime_merged_${System.currentTimeMillis()}.pdf")
            merger.destinationFileName = outputFile.absolutePath
            merger.mergeDocuments(null)

            txtStatus.text = "Merged PDF saved:\\n${outputFile.absolutePath}"
            Toast.makeText(this, "Merge successful!", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            txtStatus.text = "Merge failed: ${e.message}"
            Toast.makeText(this, "Merge failed: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
