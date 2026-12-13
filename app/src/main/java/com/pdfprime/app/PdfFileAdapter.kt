package com.pdfprime.app

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PdfFileAdapter(
    private val pdfUris: MutableList<Uri>,
    private val contentResolver: ContentResolver
) : RecyclerView.Adapter<PdfFileAdapter.ViewHolder>(),
    DragItemTouchHelper.DragAdapter {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtFileName: TextView = itemView.findViewById(R.id.txtPdfName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pdf, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = pdfUris.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.txtFileName.text = getFileName(pdfUris[position])
    }

    private fun getFileName(uri: Uri): String {
        var name = "PDF File"
        val cursor = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = it.getString(index)
            }
        }
        return name
    }

    // Drag reorder logic
    override fun onItemMove(fromPosition: Int, toPosition: Int) {
        val item = pdfUris.removeAt(fromPosition)
        pdfUris.add(toPosition, item)
        notifyItemMoved(fromPosition, toPosition)
    }
}
