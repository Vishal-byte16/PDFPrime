package com.pdfprime.app

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.FrameLayout
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.viewpager2.widget.ViewPager2
import kotlin.math.max
import kotlin.math.min

/**
 * A custom TextView that can be dragged and resized (via pinch-to-zoom) within a FrameLayout.
 * It syncs its state with a [PdfTextItem].
 */
class DraggableResizableTextView(
    context: Context,
    private val item: PdfTextItem,
    private val onSelect: (PdfTextItem) -> Unit
) : AppCompatTextView(context) {

    private var lastX = 0f
    private var lastY = 0f
    private var isDragging = false
    private var viewPager: ViewPager2? = null

    // Explicitly define the listener to avoid some lint issues
    private val scaleListener = object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            item.scale *= detector.scaleFactor
            item.scale = max(0.5f, min(item.scale, 4.0f))
            updateAppearance()
            return true
        }
    }

    private val scaleDetector = ScaleGestureDetector(context, scaleListener)

    private val gestureListener = object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            onSelect(item)
            updateAppearance()
            return true
        }
    }

    private val gestureDetector = GestureDetector(context, gestureListener)

    init {
        layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        )
        
        setPadding(24, 16, 24, 16)
        updateAppearance()

        setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            gestureDetector.onTouchEvent(event)
            handleDrag(event)
            true
        }
    }

    /**
     * Connects a ViewPager2 to this view so that swiping can be disabled while dragging text.
     */
    fun attachViewPager(pager: ViewPager2) {
        this.viewPager = pager
    }

    /**
     * Updates the view's visual state based on the current [item] properties.
     */
    fun updateAppearance() {
        text = item.text
        setTextColor(item.color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f * item.scale)
        typeface = item.typeface ?: Typeface.DEFAULT_BOLD
        
        // Sync position using translation properties for better performance/compatibility
        translationX = item.x
        translationY = item.y

        // Update background based on selection state
        background = ContextCompat.getDrawable(context,
            if (item.selected) R.drawable.bg_text_selected 
            else R.drawable.bg_text_normal
        )
    }

    private fun handleDrag(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.rawX
                lastY = event.rawY
                isDragging = true
                
                // Prevent parent from intercepting touch (e.g. scrolling)
                parent?.requestDisallowInterceptTouchEvent(true)
                viewPager?.isUserInputEnabled = false
                
                // Select the item if it's not already selected
                if (!item.selected) {
                    onSelect(item)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                // Don't drag if we are currently scaling
                if (isDragging && !scaleDetector.isInProgress) {
                    val dx = event.rawX - lastX
                    val dy = event.rawY - lastY

                    // Update item coordinates
                    item.x += dx
                    item.y += dy
                    
                    // Update view position
                    translationX = item.x
                    translationY = item.y

                    lastX = event.rawX
                    lastY = event.rawY
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                viewPager?.isUserInputEnabled = true
            }
        }
    }
}
