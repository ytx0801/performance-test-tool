package com.example.telemetry

import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

/**
 * Tracks real VSync frame intervals via Choreographer on the main thread.
 * Safe to poll from any background coroutine at configurable intervals.
 */
class FpsTracker {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var isRunning = false

    @Volatile
    private var targetRefreshRate: Float = 60f

    private var lastFrameNanos: Long = 0L
    private var windowStartNanos: Long = 0L
    private var framesInWindow: Int = 0
    private var totalFrameDurationNs: Long = 0L
    private val jankCounter = AtomicInteger(0)

    private val currentFps = AtomicReference(60f)
    private val currentFrameTimeMs = AtomicReference(16.67f)

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning) return

            if (lastFrameNanos != 0L) {
                val deltaNs = (frameTimeNanos - lastFrameNanos).coerceAtLeast(1_000_000L)
                val deltaMs = deltaNs / 1_000_000f
                val budgetMs = 1000f / targetRefreshRate.coerceAtLeast(30f)

                if (deltaMs > budgetMs * 1.55f && deltaMs < 500f) {
                    jankCounter.incrementAndGet()
                }

                framesInWindow++
                totalFrameDurationNs += deltaNs

                val windowElapsedNs = frameTimeNanos - windowStartNanos
                if (windowElapsedNs >= 450_000_000L && framesInWindow > 0) {
                    val avgDurationNs = totalFrameDurationNs.toDouble() / framesInWindow
                    val measuredFps = (1_000_000_000.0 / avgDurationNs)
                        .toFloat()
                        .coerceIn(1f, targetRefreshRate.coerceAtLeast(60f) + 2f)
                    val avgFrameMs = (avgDurationNs / 1_000_000.0).toFloat()

                    currentFps.set((measuredFps * 10f).roundToInt() / 10f)
                    currentFrameTimeMs.set((avgFrameMs * 100f).roundToInt() / 100f)

                    windowStartNanos = frameTimeNanos
                    framesInWindow = 0
                    totalFrameDurationNs = 0L
                }
            } else {
                windowStartNanos = frameTimeNanos
            }

            lastFrameNanos = frameTimeNanos
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun updateRefreshRate(refreshRateHz: Float) {
        if (refreshRateHz >= 30f) {
            targetRefreshRate = refreshRateHz
        }
    }

    fun start() {
        if (isRunning) return
        isRunning = true
        lastFrameNanos = 0L
        windowStartNanos = 0L
        framesInWindow = 0
        totalFrameDurationNs = 0L
        jankCounter.set(0)
        mainHandler.post {
            if (isRunning) {
                Choreographer.getInstance().postFrameCallback(frameCallback)
            }
        }
    }

    fun stop() {
        isRunning = false
        mainHandler.post {
            runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
        }
    }

    fun pollFpsAndResetJank(): Triple<Float, Float, Int> {
        val janks = jankCounter.getAndSet(0)
        return Triple(currentFps.get(), currentFrameTimeMs.get(), janks)
    }
}
