package com.pdfprime.app

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import com.pdfprime.app.databinding.ActivityImageToPdfBinding
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import java.io.File
import java.io.FileOutputStream

class ImageToPdfActivity : AppCompatActivity() {
    private lateinit var binding: ActivityImageToPdfBinding
    private val imageUris = mutableListOf<Uri>()
    private lateinit var imageAdapter: ImagePreviewAdapter

    private val pickImagesLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data ?: return@registerForActivityResult
                val incoming = mutableListOf<Uri>()
                data.clipData?.let { clip ->
                    for (i in 0 until clip.itemCount) incoming.add(clip.getItemAt(i).uri)
                } ?: data.data?.let { incoming.add(it) }

                incoming.forEach { uri ->
                    try {
                        contentResolver.takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: SecurityException) { }
                    if (!imageUris.contains(uri)) imageUris.add(uri)
                }
                imageAdapter.notifyDataSetChanged()
                binding.recyclerImages.visibility =
                    if (imageUris.isEmpty()) View.GONE else View.VISIBLE
                binding.btnCreatePdf.isEnabled = imageUris.isNotEmpty()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        binding = ActivityImageToPdfBinding.inflate(layoutInflater)
        setContentView(binding.root)

        imageAdapter = ImagePreviewAdapter(imageUris)
        binding.recyclerImages.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.recyclerImages.adapter = imageAdapter
        ItemTouchHelper(DragItemTouchHelper(imageAdapter)).attachToRecyclerView(binding.recyclerImages)

        binding.btnPickImages.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                addCategory(Intent.CATEGORY_OPENABLE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            pickImagesLauncher.launch(intent)
        }

        binding.btnCreatePdf.setOnClickListener {
            if (imageUris.isEmpty()) {
                Toast.makeText(this, "Select at least one image", Toast.LENGTH_SHORT).show()
            } else createPdf()
        }
    }

    private fun createPdf() {
        binding.btnCreatePdf.isEnabled = false
        binding.btnCreatePdf.text = "Creating PDF…"
        Thread {
            var output: File? = null
            try {
                PDDocument().use { pdf ->
                    imageUris.forEachIndexed { index, uri ->
                        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: throw IllegalStateException("Could not read image ${index + 1}")
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sample = 1
                        while (bounds.outWidth / sample > 1800 || bounds.outHeight / sample > 2400) {
                            sample *= 2
                        }
                        val bitmap = BitmapFactory.decodeByteArray(
                            bytes, 0, bytes.size,
                            BitmapFactory.Options().apply { inSampleSize = sample }
                        ) ?: throw IllegalArgumentException("Unsupported or damaged image ${index + 1}")
                        try {
                            val pageSize = PDRectangle.A4
                            val page = PDPage(pageSize)
                            pdf.addPage(page)
                            val image = LosslessFactory.createFromImage(pdf, bitmap)
                            val margin = 24f
                            val maxWidth = pageSize.width - margin * 2
                            val maxHeight = pageSize.height - margin * 2
                            val scale = minOf(maxWidth / bitmap.width, maxHeight / bitmap.height)
                            val width = bitmap.width * scale
                            val height = bitmap.height * scale
                            val x = (pageSize.width - width) / 2f
                            val y = (pageSize.height - height) / 2f
                            PDPageContentStream(pdf, page).use { stream ->
                                stream.drawImage(image, x, y, width, height)
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                    output = File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS)
                        ?: filesDir, "PDFPrime_images_${System.currentTimeMillis()}.pdf")
                    pdf.save(output)
                }
                runOnUiThread {
                    binding.btnCreatePdf.isEnabled = true
                    binding.btnCreatePdf.text = "Create PDF"
                    Toast.makeText(this, "PDF created: ${output?.name}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.btnCreatePdf.isEnabled = true
                    binding.btnCreatePdf.text = "Create PDF"
                    Toast.makeText(this, "Could not create PDF: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }
}
