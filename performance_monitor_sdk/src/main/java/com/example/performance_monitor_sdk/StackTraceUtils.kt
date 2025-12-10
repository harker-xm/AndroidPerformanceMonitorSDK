package com.example.performance_monitor_sdk

object StackTraceUtils {

    fun getMainThreadStack(): String {
        val sb = StringBuilder()
        val mainThread = Thread.getAllStackTraces().keys.firstOrNull { it.name == "main" }
            ?: return "Main thread not found"

        mainThread.stackTrace.forEach { el ->
            sb.append(el.toString())
            sb.append("\n")
        }
        return sb.toString()
    }
}
