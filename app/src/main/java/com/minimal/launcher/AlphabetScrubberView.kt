package com.minimal.launcher

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/**
 * Smooth right-edge alphabet scrubber with animated cosine wave displacement
 * and scroll-synced active letter highlight.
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
    private var scrollHighlightIndex: Int = -1
    private var touchY: Float = -1f
    private var waveProgress: Float = 0f

    private var primaryColor: Int = 0xFFFFFFFF.toInt()
    private var mutedRgb: Int = 0x00FFFFFF
    private var useShadow: Boolean = true

    private val density = resources.displayMetrics.density
    private val baseTextSize = 10f * density
    private var maxWaveDisplacement = 26f * density

    fun setWaveAmplitudeDp(dp: Float) {
        maxWaveDisplacement = dp.coerceIn(0f, 56f) * density
        invalidate()
    }

    private val letterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setShadowLayer(4f, 0f, 1f, 0x80000000.toInt())
    }

    private var waveAnimator: ValueAnimator? = null

    fun setThemeColors(primary: Int, hasShadow: Boolean) {
        primaryColor = primary
        mutedRgb = primary and 0x00FFFFFF
        useShadow = hasShadow
        if (hasShadow) {
            letterPaint.setShadowLayer(4f, 0f, 1f, 0x80000000.toInt())
        } else {
            letterPaint.clearShadowLayer()
        }
        invalidate()
    }

    fun setHighlightedLetter(letter: Char?) {
        val next = if (letter == null) -1 else letters.indexOf(letter)
        if (next != scrollHighlightIndex) {
            scrollHighlightIndex = next
            invalidate()
        }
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
            val rawInfluence = if (touchY >= 0f && waveProgress > 0f) {
                val dist = abs(centerY - touchY)
                if (dist < waveRadius) {
                    0.5f * (1f + cos((dist / waveRadius) * PI).toFloat()) * waveProgress
                } else 0f
            } else 0f

            val isSelected = index == activeIndex || (activeIndex < 0 && index == scrollHighlightIndex)
            val xOffset = -maxWaveDisplacement * rawInfluence
            letterPaint.textSize = baseTextSize + (5.5f * density * rawInfluence) + (if (isSelected && activeIndex < 0) 1.5f * density else 0f)

            val alpha = if (isSelected) {
                255
            } else {
                (125 + (130 * rawInfluence).toInt()).coerceIn(125, 255)
            }
            letterPaint.color = (alpha shl 24) or mutedRgb

            val baseline = centerY - (letterPaint.descent() + letterPaint.ascent()) / 2f
            canvas.drawText(ch.toString(), baseX + xOffset, baseline, letterPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onScrubStateChanged?.invoke(true)
                animateWaveTo(1f)
                updateTouch(event.y)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                updateTouch(event.y)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activeIndex = -1
                onScrubStateChanged?.invoke(false)
                animateWaveTo(0f)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun animateWaveTo(target: Float) {
        waveAnimator?.cancel()
        waveAnimator = ValueAnimator.ofFloat(waveProgress, target).apply {
            duration = if (target > 0f) 140L else 220L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                waveProgress = anim.animatedValue as Float
                if (target == 0f && waveProgress <= 0.01f) {
                    touchY = -1f
                }
                invalidate()
            }
            start()
        }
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
