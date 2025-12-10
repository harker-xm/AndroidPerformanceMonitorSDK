package com.example.mysdk.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.min

/**
 * 简单的实时 FPS 折线图：
 * - 保存最近 capacity 个样本
 * - Y 轴范围 0..maxFps（默认为 60）
 * - 会在 setSample(value) 时自动 invalidate()
 */
class FpsChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val capacity = 120
    private val samples = FloatArray(capacity)
    private var head = 0
    private var size = 0

    private var maxFps = 60f

    private val gridPaint = Paint().apply {
        isAntiAlias = true
        strokeWidth = 1f
    }

    private val linePaint = Paint().apply {
        isAntiAlias = true
        strokeWidth = 4f
        // 默认颜色（系统会给默认）
    }

    private val fillPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        alpha = 40
    }

    fun setMaxFps(m: Int) {
        maxFps = max(30f, m.toFloat())
    }

    fun addSample(fps: Float) {
        val v = min(maxFps, max(0f, fps))
        samples[head] = v
        head = (head + 1) % capacity
        if (size < capacity) size++
        postInvalidateOnAnimation()
    }

    fun clear() {
        head = 0
        size = 0
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        // grid lines
        val gridCount = 4
        for (i in 0..gridCount) {
            val y = i * h / gridCount
            canvas.drawLine(0f, y, w, y, gridPaint)
        }

        if (size <= 1) return

        val stepX = w / (capacity - 1)
        // draw polyline
        var index = (head - size + capacity) % capacity
        var prevX = 0f
        var prevY = 0f
        var ix = 0
        while (ix < size) {
            val v = samples[index]
            val x = ix * stepX
            val y = h - (v / maxFps) * h
            if (ix > 0) {
                canvas.drawLine(prevX, prevY, x, y, linePaint)
            }
            prevX = x
            prevY = y
            index = (index + 1) % capacity
            ix++
        }
    }
}
