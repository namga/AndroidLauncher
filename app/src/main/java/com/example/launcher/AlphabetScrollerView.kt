package com.example.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

class AlphabetScrollerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val alphabet = "#ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
    }
    private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var selectedIndex = -1
    private var currentTextColor: Int = 0xFFBBBBBB.toInt()
    private var accentColor: Int = 0xFF8585FF.toInt()
    private var bubbleProgress = 0f
    private var bubbleY = 0f
    private var scrubListener: ((Char) -> Unit)? = null
    private var selectionAnimator: ValueAnimator? = null

    init {
        isFocusable = true
        isClickable = true
        contentDescription = "Scroll apps alphabetically"
    }

    fun setOnScrubListener(listener: (Char) -> Unit) {
        scrubListener = listener
    }

    fun setTextColor(color: Int) {
        currentTextColor = color
        invalidate()
    }

    fun setAccentColor(color: Int) {
        accentColor = color
        invalidate()
    }

    private fun letterY(index: Int): Float =
        height * (index + 0.5f) / alphabet.length

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (height <= 0) return

        val railX = width - 14f * density
        alphabet.forEachIndexed { index, letter ->
            paint.color = if (index == selectedIndex) accentColor else currentTextColor
            paint.alpha = if (index == selectedIndex) 255 else 190
            paint.textSize = (if (index == selectedIndex) 10f else 9f) * density
            val centerY = letterY(index)
            canvas.drawText(
                letter.toString(),
                railX,
                centerY - (paint.ascent() + paint.descent()) / 2,
                paint,
            )
        }

        if (selectedIndex >= 0 && bubbleProgress > 0f) {
            val bubbleX = width - 52f * density
            val radius = 18f * density * (0.8f + 0.2f * bubbleProgress)
            bubblePaint.color = accentColor
            bubblePaint.alpha = (235 * bubbleProgress).toInt()
            canvas.drawCircle(bubbleX, bubbleY, radius, bubblePaint)

            paint.color = 0xFFFFFFFF.toInt()
            paint.alpha = (255 * bubbleProgress).toInt()
            paint.textSize = 23f * density
            canvas.drawText(
                alphabet[selectedIndex].toString(),
                bubbleX,
                bubbleY - (paint.ascent() + paint.descent()) / 2,
                paint,
            )
        }
    }

    private fun updateSelection(y: Float) {
        if (height <= 0) return
        val index = ((y / height) * alphabet.length)
            .toInt()
            .coerceIn(0, alphabet.lastIndex)
        if (selectedIndex == index) return

        selectedIndex = index
        selectionAnimator?.cancel()
        val startY = if (bubbleProgress > 0f) bubbleY else letterY(index)
        val targetY = letterY(index)
        bubbleProgress = 0f
        selectionAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 100L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val progress = it.animatedValue as Float
                bubbleY = startY + (targetY - startY) * progress
                bubbleProgress = progress
                invalidate()
            }
            start()
        }
        scrubListener?.invoke(alphabet[index])
        invalidate()
    }

    fun clearSelection() {
        selectionAnimator?.cancel()
        selectedIndex = -1
        bubbleProgress = 0f
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                updateSelection(event.y)
                return true
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                performClick()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
