package com.example.telemetry

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES20

data class GpuHardwareDetails(
    val renderer: String,
    val vendor: String,
    val version: String,
)

object GpuInfoReader {
    @Volatile
    private var cached: GpuHardwareDetails? = null

    fun readGpuDetails(): GpuHardwareDetails {
        cached?.let { return it }
        return synchronized(this) {
            cached?.let { return it }
            val result = queryOffscreenEgl()
            cached = result
            result
        }
    }

    private fun queryOffscreenEgl(): GpuHardwareDetails {
        return try {
            val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            if (display == EGL14.EGL_NO_DISPLAY) {
                return fallbackDetails()
            }
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return fallbackDetails()
            }

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) ||
                numConfigs[0] == 0 || configs[0] == null
            ) {
                EGL14.eglTerminate(display)
                return fallbackDetails()
            }

            val pbufferAttribs = intArrayOf(
                EGL14.EGL_WIDTH, 1,
                EGL14.EGL_HEIGHT, 1,
                EGL14.EGL_NONE,
            )
            val surface = EGL14.eglCreatePbufferSurface(display, configs[0], pbufferAttribs, 0)
            val contextAttribs = intArrayOf(
                EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
                EGL14.EGL_NONE,
            )
            val context = EGL14.eglCreateContext(
                display,
                configs[0],
                EGL14.EGL_NO_CONTEXT,
                contextAttribs,
                0,
            )

            if (surface == EGL14.EGL_NO_SURFACE || context == EGL14.EGL_NO_CONTEXT) {
                if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                EGL14.eglTerminate(display)
                return fallbackDetails()
            }

            EGL14.eglMakeCurrent(display, surface, surface, context)
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER)?.trim().orEmpty()
            val vendor = GLES20.glGetString(GLES20.GL_VENDOR)?.trim().orEmpty()
            val glVersion = GLES20.glGetString(GLES20.GL_VERSION)?.trim().orEmpty()

            EGL14.eglMakeCurrent(
                display,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT,
            )
            EGL14.eglDestroySurface(display, surface)
            EGL14.eglDestroyContext(display, context)
            EGL14.eglTerminate(display)

            GpuHardwareDetails(
                renderer = renderer.ifBlank { "OpenGL ES GPU" },
                vendor = vendor.ifBlank { "Unknown" },
                version = glVersion.ifBlank { "OpenGL ES" },
            )
        } catch (_: Throwable) {
            fallbackDetails()
        }
    }

    private fun fallbackDetails(): GpuHardwareDetails {
        return GpuHardwareDetails(
            renderer = "GPU Telemetry Ready",
            vendor = "Android Graphics",
            version = "OpenGL ES",
        )
    }
}
