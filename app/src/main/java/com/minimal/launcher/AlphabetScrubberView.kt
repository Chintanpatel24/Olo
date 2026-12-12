package com.minimal.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/**
 * Niagara-inspired right-edge alphabet scrubber with smooth cosine wave displacement.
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
    private val baseTextSize = 10.5f * density
    private val maxWaveDisplacement = 24f * density

    private val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setShadowLayer(4f, 0f, 1f, 0x80000000.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (letters.isEmpty() || height <= 0) return

        val availableHeight = (height - paddingTop - paddingBottom).toFloat()
        val step = availableHeight / letters.size
        val baseX = width - 16f * density
        val waveRadius = 4.5f * step

        letters.forEachIndexed { index, ch ->
            val centerY = paddingTop + step * (index + 0.5f)
            val influence = if (touchY >= 0f) {
                val dist = abs(centerY - touchY)
                if (dist < waveRadius) {
                    0.5f * (1f + cos((dist / waveRadius) * PI).toFloat())
                } else 0f
            } else 0f

            val xOffset = -maxWaveDisplacement * influence
            val isActive = index == activeIndex
            letterPaint.textSize = baseTextSize + (5f * density * influence)
            val alpha = if (isActive) 255 else (140 + (115 * influence).toInt()).coerceIn(140, 255)
            letterPaint.color = (alpha shl 24) or 0x00FFFFFF

            val baseline = centerY - (letterPaint.descent() + letterPaint.ascent()) / 2f
            canvas.drawText(ch.toString(), baseX + xOffset, baseline, letterPaint)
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
