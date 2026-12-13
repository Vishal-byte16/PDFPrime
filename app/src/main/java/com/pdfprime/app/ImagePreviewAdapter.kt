package com.pdfprime.app

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

class ImagePreviewAdapter(
    private val imageUris: MutableList<Uri>
) : RecyclerView.Adapter<ImagePreviewAdapter.ViewHolder>(),
    DragItemTouchHelper.DragAdapter {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgPreview: ImageView = itemView.findViewById(R.id.imgPreview)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_image_preview, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = imageUris.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.imgPreview.setImageURI(imageUris[position])
    }

    // 🔥 THIS enables drag reorder visually
    override fun onItemMove(fromPosition: Int, toPosition: Int) {
        val item = imageUris.removeAt(fromPosition)
        imageUris.add(toPosition, item)
        notifyItemMoved(fromPosition, toPosition)
    }
}
