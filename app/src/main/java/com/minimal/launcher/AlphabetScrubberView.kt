package com.minimal.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/**
 * Minimal right-edge A-Z scrubber with subtle wave-style horizontal offset
 * and haptic feedback on letter change.
 */
class AlphabetScrubberView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onLetterSelected: ((Char) -> Unit)? = null
    var onScrubStateChanged: ((Boolean) -> Unit)? = null

    private val letters: List<Char> = ('A'..'Z').toList() + '#'
    private var activeIndex: Int = -1
    private var touchY: Float = -1f

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 11f * density
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setShadowLayer(3f, 0f, 1f, 0x66000000)
    }
    private val activePaint = Paint(paint).apply {
        color = 0xFFFFFFFF.toInt()
        textSize = 14f * density
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (letters.isEmpty() || height <= 0) return

        val availableHeight = (height - paddingTop - paddingBottom).toFloat()
        val step = availableHeight / letters.size
        val baseX = width - 12f * density
        val waveRadius = 3.5f * step

        letters.forEachIndexed { index, ch ->
            val centerY = paddingTop + step * (index + 0.5f)
            val isActive = index == activeIndex
            val p = if (isActive) activePaint else paint

            val xOffset = if (touchY >= 0f) {
                val dist = abs(centerY - touchY)
                if (dist < waveRadius) {
                    val ratio = 1f - (dist / waveRadius)
                    -10f * density * ratio * ratio
                } else 0f
            } else 0f

            val baseline = centerY - (p.descent() + p.ascent()) / 2f
            canvas.drawText(ch.toString(), baseX + xOffset, baseline, p)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onScrubStateChanged?.invoke(true)
                updateTouch(event.y)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateTouch(event.y)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activeIndex = -1
                touchY = -1f
                onScrubStateChanged?.invoke(false)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun updateTouch(y: Float) {
        touchY = y
        val availableHeight = (height - paddingTop - paddingBottom).coerceAtLeast(1).toFloat()
        val normalized = ((y - paddingTop) / availableHeight).coerceIn(0f, 0.9999f)
        val index = (normalized * letters.size).toInt()
        if (index != activeIndex) {
            activeIndex = index
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onLetterSelected?.invoke(letters[index])
        }
        invalidate()
    }
}
