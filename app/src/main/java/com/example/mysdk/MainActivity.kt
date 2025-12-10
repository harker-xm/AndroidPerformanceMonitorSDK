package com.example.mysdk

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button
import android.widget.TextView
import com.example.mysdk.ui.FpsChartView
import com.example.performance_monitor_sdk.PerformanceMonitor
import java.util.concurrent.atomic.AtomicInteger

class MainActivity : AppCompatActivity() {

    private lateinit var tvFps: TextView
    private lateinit var fpsChart: FpsChartView
    private lateinit var tvJankCount: TextView
    private lateinit var btnSimulateJank: Button
    private lateinit var tvLooperAlert: TextView
    private lateinit var tvAnr: TextView

    private val mainHandler = Handler(Looper.getMainLooper())
    private val jankCounter = AtomicInteger(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvFps = findViewById(R.id.tvFps)
        fpsChart = findViewById(R.id.fpsChart)
        tvJankCount = findViewById(R.id.tvJankCount)
        btnSimulateJank = findViewById(R.id.btnSimulateJank)
        tvLooperAlert = findViewById(R.id.tvLooperAlert)
        tvAnr = findViewById(R.id.tvAnr)

        btnSimulateJank.setOnClickListener {
            // 在主线程制造明显卡顿。真实环境请谨慎使用。
            mainHandler.post {
                try {
                    Thread.sleep(500) // 500ms 卡顿
                } catch (e: Exception) { }
            }
        }
    }

    override fun onResume() {
        super.onResume()

        // FPS 监控：每帧回调
        PerformanceMonitor.startFpsMonitor { instantFps, avgFps, frameDurationMs, isJank ->
            // 更新 UI（主线程）
            runOnUiThread {
                tvFps.text = "FPS: ${avgFps} (instant ${instantFps})  帧耗时: ${frameDurationMs}ms"
                fpsChart.addSample(instantFps.toFloat())
                if (isJank) {
                    val count = jankCounter.incrementAndGet()
                    tvJankCount.text = "Jank: $count"
                }
            }
        }

        // LooperMonitor：阈值 100ms，超过后显示到 tvLooperAlert
        PerformanceMonitor.startLooperMonitor(100L) { msg, durationMs ->
            runOnUiThread {
                val prev = tvLooperAlert.text.toString()
                val entry = "LongMsg: ${durationMs}ms - ${msg}\n"
                tvLooperAlert.text = entry + prev
            }
        }

        // ANR 监控：保持原本回调逻辑
        PerformanceMonitor.startAnrMonitor { stack ->
            runOnUiThread {
                tvAnr.text = "ANR Detected:\n$stack"
            }
        }
    }

    override fun onPause() {
        super.onPause()
        PerformanceMonitor.stopFpsMonitor()
        PerformanceMonitor.stopLooperMonitor()
        PerformanceMonitor.stopAnrMonitor()
    }
}
