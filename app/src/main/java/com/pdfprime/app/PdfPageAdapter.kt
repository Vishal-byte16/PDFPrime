package com.pdfprime.app

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

class PdfPageAdapter(
    private val pages: List<Bitmap>,
    private val pageOverlays: List<FrameLayout>
) : RecyclerView.Adapter<PdfPageAdapter.PageVH>() {

    inner class PageVH(val root: FrameLayout) :
        RecyclerView.ViewHolder(root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageVH {
        val root = LayoutInflater.from(parent.context)
            .inflate(R.layout.page_pdf, parent, false) as FrameLayout
        return PageVH(root)
    }

    override fun onBindViewHolder(holder: PageVH, position: Int) {
        val image = holder.root.findViewById<ImageView>(R.id.pdfImage)
        image.setImageBitmap(pages[position])

        // remove old overlays
        if (holder.root.childCount > 1) {
            holder.root.removeViews(1, holder.root.childCount - 1)
        }

        val overlay = pageOverlays[position]
        (overlay.parent as? ViewGroup)?.removeView(overlay)
        holder.root.addView(
            overlay,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    override fun getItemCount(): Int = pages.size
}
