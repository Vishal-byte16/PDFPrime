package com.pdfprime.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityOptionsCompat
import com.pdfprime.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // PDF picker
    private val pickPdf =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) {
                Toast.makeText(this, "No PDF selected", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }

            try {
                // Persist permission (important)
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )

                // 🔥 PASS READ PERMISSION TO EditPdfActivity
                val intent = Intent(this, EditPdfActivity::class.java).apply {
                    data = uri
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                startActivity(intent)

            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(this, "Failed to open PDF", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        binding.root.startAnimation(fadeIn)

        animateButtons()

        binding.btnMergePDF.setOnClickListener { openActivity(MergeActivity::class.java) }
        binding.btnSplitPDF.setOnClickListener { openActivity(SplitActivity::class.java) }
        binding.btnCompressPDF.setOnClickListener { openActivity(CompressActivity::class.java) }
        binding.btnImageToPdf.setOnClickListener { openActivity(ImageToPdfActivity::class.java) }

        binding.btnEditPDF.setOnClickListener {
            pickPdf.launch(arrayOf("application/pdf"))
        }
    }

    private fun animateButtons() {
        val slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up)
        binding.btnMergePDF.startAnimation(slideUp)
        binding.btnSplitPDF.postDelayed({ binding.btnSplitPDF.startAnimation(slideUp) }, 100)
        binding.btnCompressPDF.postDelayed({ binding.btnCompressPDF.startAnimation(slideUp) }, 200)
        binding.btnImageToPdf.postDelayed({ binding.btnImageToPdf.startAnimation(slideUp) }, 300)
    }

    private fun openActivity(clazz: Class<*>) {
        val intent = Intent(this, clazz)
        val options = ActivityOptionsCompat.makeCustomAnimation(
            this,
            R.anim.activity_enter,
            R.anim.activity_exit
        )
        startActivity(intent, options.toBundle())
    }
}
