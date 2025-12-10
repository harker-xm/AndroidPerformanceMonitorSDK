package com.example.performance_monitor_sdk

import android.os.SystemClock
import android.view.Choreographer
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/**
 * FpsMonitor - 帧级别监控
 * start(callback) -> 每一帧都会回调一次：
 *   callback(
 *     instantaneousFps: Int,         // 1000 / frameDurationMs 的近似值（若 frameDurationMs==0 则使用 60）
 *     averagedFps: Int,              // 1s 窗口内计算的平均 fps（更平滑）
 *     frameDurationMs: Int,          // 本帧耗时（ms）
 *     isJank: Boolean                // 本帧是否被判定为 jank（默认阈值 50ms）
 *   )
 */
class FpsMonitor {

    private val choreographer = Choreographer.getInstance()
    private val running = AtomicBoolean(false)

    private var lastFrameTimeNanos = 0L
    private var windowStartTimeMs = 0L
    private var windowFrameCount = 0

    private var callback: ((instantFps: Int, avgFps: Int, frameDurationMs: Int, isJank: Boolean) -> Unit)? = null

    // jank 判定阈值（ms），可根据需要外部化
    var jankThresholdMs = 50

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running.get()) return

            val nowMs = SystemClock.uptimeMillis()

            if (lastFrameTimeNanos != 0L) {
                val frameDurationMs = ((frameTimeNanos - lastFrameTimeNanos) / 1_000_000L).toInt().coerceAtLeast(1)
                val instantFps = if (frameDurationMs > 0) (1000f / frameDurationMs).roundToInt() else 60

                // 更新 1s 窗口统计
                if (windowStartTimeMs == 0L) {
                    windowStartTimeMs = nowMs
                    windowFrameCount = 0
                }
                windowFrameCount += 1
                val elapsedWindow = nowMs - windowStartTimeMs
                var avgFps = instantFps
                if (elapsedWindow >= 1000) {
                    avgFps = (windowFrameCount * 1000f / elapsedWindow).roundToInt()
                    windowFrameCount = 0
                    windowStartTimeMs = nowMs
                }

                val isJank = frameDurationMs >= jankThresholdMs

                callback?.invoke(instantFps, avgFps, frameDurationMs, isJank)
            } else {
                // first frame
            }

            lastFrameTimeNanos = frameTimeNanos
            choreographer.postFrameCallback(this)
        }
    }

    @Synchronized
    fun start(cb: (instantFps: Int, avgFps: Int, frameDurationMs: Int, isJank: Boolean) -> Unit) {
        callback = cb
        if (running.compareAndSet(false, true)) {
            lastFrameTimeNanos = 0L
            windowStartTimeMs = 0L
            windowFrameCount = 0
            choreographer.postFrameCallback(frameCallback)
        }
    }

    @Synchronized
    fun stop() {
        running.set(false)
        callback = null
        // removeFrameCallback 无参数移除所有同类回调并非安全 API，但我们尽力清理
        choreographer.removeFrameCallback(frameCallback)
    }
}
