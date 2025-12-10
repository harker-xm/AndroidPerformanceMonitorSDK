package com.example.performance_monitor_sdk

import android.os.Looper
import android.os.SystemClock
import android.util.Printer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * LooperMonitor - 通过 Looper.setMessageLogging(Printer) hook 主线程消息分发开始/结束，
 * 记录每条消息处理耗时并在超过阈值时回调。
 *
 * 兼容性说明：
 * - 尝试用反射读取 Looper 的私有字段 "mLogging" 以便在 stop() 时尽量恢复原始 Printer。
 * - 若反射失败（不同 ROM/Android 版本），则在 stop() 时调用 setMessageLogging(null) 恢复默认行为。
 */
class LooperMonitor(
    private val thresholdMs: Long = 100L,
    private val onLongMessage: (msg: String, durationMs: Long) -> Unit
) {

    private val running = AtomicBoolean(false)
    private var previousPrinter: Printer? = null

    // 保存当前活跃消息开始时间（假设消息串行）
    @Volatile
    private var currentStartTime = 0L

    @Volatile
    private var currentMsgInfo: String = ""

    private val printer = Printer { x ->
        try {
            val line = x ?: ""
            // 开始标记：多数 Android 版本会打印 ">>>>> Dispatching" 或以 ">>>" 开头
            if (line.contains(">>>>>") || line.startsWith(">") || line.contains("Dispatching")) {
                currentStartTime = SystemClock.uptimeMillis()
                currentMsgInfo = line
            }
            // 结束标记：多数 Android 版本会打印 "<<<<< Finished" 或以 "<<<" 开头
            else if (line.contains("<<<<<") || line.startsWith("<") || line.contains("Finished") || line.contains("END")) {
                val end = SystemClock.uptimeMillis()
                val start = if (currentStartTime == 0L) end else currentStartTime
                val duration = end - start
                if (duration >= thresholdMs) {
                    // 触发回调，传入之前记录的消息信息（若为空则传当前行）
                    onLongMessage(currentMsgInfo.ifEmpty { line }, duration)
                }
                currentStartTime = 0L
                currentMsgInfo = ""
            } else {
                // 若打印行既非明显开始也非明显结束，仍有可能处于某些机型的中间行。
                // 我们不做额外处理以降低误判。
            }
        } catch (_: Throwable) {
            // 保护性捕获，避免任何异常影响主线程
        }
    }

    fun start() {
        if (running.compareAndSet(false, true)) {
            // 尝试通过反射读取 Looper#mLogging（私有），以便 stop 时恢复原值
            try {
                val mainLooper = Looper.getMainLooper()
                val field = Looper::class.java.getDeclaredField("mLogging")
                field.isAccessible = true
                val prev = field.get(mainLooper) as? Printer
                previousPrinter = prev
            } catch (_: Throwable) {
                // 忽略反射失败，previousPrinter 保持 null
                previousPrinter = null
            }

            // 安全地设置我们的 printer
            Looper.getMainLooper().setMessageLogging(printer)
        }
    }

    fun stop() {
        if (running.compareAndSet(true, false)) {
            try {
                // 尝试恢复之前的 Printer：优先通过 setMessageLogging(prev) 恢复
                if (previousPrinter != null) {
                    Looper.getMainLooper().setMessageLogging(previousPrinter)
                } else {
                    // 如果没有拿到原始 printer，则传 null 恢复默认行为
                    Looper.getMainLooper().setMessageLogging(null)
                }
            } catch (_: Throwable) {
                try {
                    Looper.getMainLooper().setMessageLogging(null)
                } catch (_: Throwable) {
                    // 极端兼容保护：即便恢复失败，也不要抛异常
                }
            } finally {
                currentStartTime = 0L
                currentMsgInfo = ""
                previousPrinter = null
            }
        }
    }
}
