# Android 性能监控 SDK

一个轻量级的 Android 性能监控工具包，用于实时监控应用的帧率（FPS）、主线程消息处理耗时（Looper）和 ANR 检测。

<img src="proj.png" alt="风景照" height="400">

## 📦 功能特性

- **FPS 监控**：实时计算瞬时帧率、平均帧率、帧耗时，并自动检测卡顿帧
- **Looper 消息监控**：通过 Hook `Looper.setMessageLogging()` 监控主线程消息处理耗时，发现耗时操作
- **ANR 检测**：基于主线程响应时间的 ANR 检测机制，捕获 ANR 时的主线程堆栈
- **可视化界面**：提供实时 FPS 折线图和监控数据展示
- **低侵入性**：监控组件可独立启停，对应用性能影响极小

## 🏗 项目结构
```text
performance-monitor/
├── performance_monitor_sdk/
│ ├── AnrMonitor.kt # ANR 检测器
│ ├── FpsMonitor.kt # FPS 监控器
│ ├── LooperMonitor.kt # Looper 消息监控器
│ ├── PerformanceMonitor.kt # 统一监控管理器
│ └── StackTraceUtils.kt # 堆栈工具类
├── ui/
│ └── FpsChartView.kt # FPS 折线图自定义 View
└── MainActivity.kt # 示例 Activity
```

## 🔧 使用方法

### 1. 添加依赖
将相关 Kotlin 文件复制到你的项目中，确保包名正确。

### 2. 初始化监控
在 Activity 或 Application 中启动监控：

```kotlin
// 启动 FPS 监控
PerformanceMonitor.startFpsMonitor { instantFps, avgFps, frameDurationMs, isJank ->
    // 处理帧率数据
    runOnUiThread {
        // 更新 UI
    }
}

// 启动 Looper 监控（默认阈值 100ms）
PerformanceMonitor.startLooperMonitor(100L) { msg, durationMs ->
    // 处理耗时消息
    runOnUiThread {
        // 显示警告
    }
}

// 启动 ANR 监控
PerformanceMonitor.startAnrMonitor { stack ->
    // 处理 ANR 堆栈
    runOnUiThread {
        // 显示 ANR 信息
    }
}
```
### 3. 停止监控
在合适的时机（如 onPause()）停止监控：
```kotlin
override fun onPause() {
    super.onPause()
    PerformanceMonitor.stopFpsMonitor()
    PerformanceMonitor.stopLooperMonitor()
    PerformanceMonitor.stopAnrMonitor()
}
```
### 4. 使用 FPS 折线图
```xml
<com.example.mysdk.ui.FpsChartView
    android:id="@+id/fpsChart"
    android:layout_width="match_parent"
    android:layout_height="200dp" />
```

## ⚙️ 配置选项
### FPS 监控
* jankThresholdMs：卡顿判定阈值（默认 50ms）
* 可在 FpsMonitor 中调整统计窗口大小
### Looper 监控
* thresholdMs：耗时消息阈值（默认 100ms）
* 支持通过反射恢复原始 Printer，确保兼容性
### ANR 监控
* 可自定义检测阈值

## 📊 监控指标说明

| 指标 | 说明 | 默认阈值 |
|------|------|----------|
| 瞬时 FPS | 当前帧的帧率 | - |
| 平均 FPS | 1秒窗口内的平均帧率 | - |
| 帧耗时 | 单帧渲染时间 | - |
| 卡顿帧 | 帧耗时 ≥ 50ms | 50ms |
| 耗时消息 | 主消息处理时间 ≥ 100ms | 100ms |
| ANR | 主线程 2秒无响应 | 2000ms |

