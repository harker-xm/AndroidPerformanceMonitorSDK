package com.example.performance_monitor_sdk

object PerformanceMonitor {

    private var fpsMonitor: FpsMonitor? = null
    private var looperMonitor: LooperMonitor? = null
    private var anrMonitor: AnrMonitor? = null

    @Synchronized
    fun startFpsMonitor(cb: (instantFps: Int, avgFps: Int, frameDurationMs: Int, isJank: Boolean) -> Unit) {
        if (fpsMonitor == null) fpsMonitor = FpsMonitor()
        fpsMonitor?.start(cb)
    }

    @Synchronized
    fun stopFpsMonitor() {
        fpsMonitor?.stop()
        fpsMonitor = null
    }

    @Synchronized
    fun startLooperMonitor(thresholdMs: Long = 100L, cb: (msg: String, durationMs: Long) -> Unit) {
        if (looperMonitor == null) {
            looperMonitor = LooperMonitor(thresholdMs, cb)
        }
        looperMonitor?.start()
    }

    @Synchronized
    fun stopLooperMonitor() {
        looperMonitor?.stop()
        looperMonitor = null
    }

    @Synchronized
    fun startAnrMonitor(cb: (stack: String) -> Unit) {
        if (anrMonitor == null) anrMonitor = AnrMonitor()
        anrMonitor?.start(cb)
    }

    @Synchronized
    fun stopAnrMonitor() {
        anrMonitor?.stop()
        anrMonitor = null
    }
}
