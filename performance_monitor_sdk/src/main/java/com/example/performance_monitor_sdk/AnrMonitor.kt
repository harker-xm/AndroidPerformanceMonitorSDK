package com.example.performance_monitor_sdk

import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class AnrMonitor {

    private val running = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()

    private var callback: ((String) -> Unit)? = null

    fun start(cb: (String) -> Unit) {
        callback = cb
        if (running.compareAndSet(false, true)) {
            monitor()
        }
    }

    fun stop() {
        running.set(false)
        callback = null
    }

    private fun monitor() {
        executor.execute {
            while (running.get()) {

                val start = SystemClock.uptimeMillis()
                val lock = java.lang.Object()

                mainHandler.post {
                    synchronized(lock) { lock.notify() }
                }

                synchronized(lock) {
                    try {
                        lock.wait(2000)
                    } catch (_: Exception) { }
                }

                val delay = SystemClock.uptimeMillis() - start

                if (delay > 2000) {
                    val stack = StackTraceUtils.getMainThreadStack()
                    callback?.invoke(stack)
                }
            }
        }
    }
}
