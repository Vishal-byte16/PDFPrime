package com.pdfprime.app

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.io.File

class SplitActivity : AppCompatActivity() {
    private var selectedUri: Uri? = null
    private lateinit var txtStatus: TextView
    private lateinit var edtPage: EditText
    private lateinit var recycler: RecyclerView

    private val pickPdfLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                selectedUri = uri
                recycler.adapter = PdfFileAdapter(mutableListOf(uri), contentResolver)
                txtStatus.text = "Selected: ${uri.lastPathSegment ?: "PDF"}"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        setContentView(R.layout.activity_split)
        txtStatus = findViewById(R.id.txtSplitStatus)
        edtPage = findViewById(R.id.edtPageNumber)
        recycler = findViewById(R.id.recyclerSingleFile)
        recycler.layoutManager = LinearLayoutManager(this)
        findViewById<Button>(R.id.btnSelectSinglePdf).setOnClickListener {
            pickPdfLauncher.launch(arrayOf("application/pdf"))
        }
        findViewById<Button>(R.id.btnSplitNow).setOnClickListener {
            val page = edtPage.text.toString().toIntOrNull()
            if (selectedUri == null || page == null) {
                Toast.makeText(this, "Select a PDF and enter a page number", Toast.LENGTH_SHORT).show()
            } else splitPdf(page)
        }
    }

    // The entered page is the number of pages in the first output (1..totalPages-1).
    private fun splitPdf(splitAfterPage: Int) {
        try {
            val source = File(cacheDir, "split_source_${System.currentTimeMillis()}.pdf")
            contentResolver.openInputStream(selectedUri!!)?.use { input ->
                source.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("Unable to open selected PDF")

            PDDocument.load(source).use { original ->
                val total = original.numberOfPages
                if (splitAfterPage !in 1 until total) {
                    Toast.makeText(this, "Enter a page between 1 and ${total - 1}", Toast.LENGTH_LONG).show()
                    return
                }
                val outDir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: filesDir
                val stamp = System.currentTimeMillis()
                val first = File(outDir, "PDFPrime_split_part1_$stamp.pdf")
                val second = File(outDir, "PDFPrime_split_part2_$stamp.pdf")
                PDDocument().use { part1 ->
                    for (i in 0 until splitAfterPage) part1.importPage(original.getPage(i))
                    part1.save(first)
                }
                PDDocument().use { part2 ->
                    for (i in splitAfterPage until total) part2.importPage(original.getPage(i))
                    part2.save(second)
                }
                txtStatus.text = "Split successful!\nPart 1: ${first.absolutePath}\nPart 2: ${second.absolutePath}"
                Toast.makeText(this, "Created both PDF parts", Toast.LENGTH_LONG).show()
            }
            source.delete()
        } catch (e: Exception) {
            txtStatus.text = "Split failed: ${e.message}"
            Toast.makeText(this, "Split failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
