package com.cca.app.x11

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.Surface
import kotlin.math.roundToInt

/**
 * Bridges Android SurfaceView/ANativeWindow to the embedded X11 server (libXlorie)
 * and handles dynamic xrandr DPI/resolution updates and clipboard sync.
 */
class X11SurfaceBridge(private val context: Context) {

    private var currentSurface: Surface? = null
    private var virtualWidth: Int = 1280
    private var virtualHeight: Int = 720
    private var scaleFactor: Float = 1.5f

    fun attachSurface(surface: Surface, widthPx: Int, heightPx: Int, density: Float) {
        currentSurface = surface
        updateViewport(widthPx, heightPx, density)
    }

    fun detachSurface() {
        currentSurface = null
    }

    fun updateViewport(widthPx: Int, heightPx: Int, density: Float) {
        scaleFactor = (density / 1.5f).coerceIn(1.0f, 2.5f)
        virtualWidth = (widthPx / scaleFactor).roundToInt().coerceAtLeast(640)
        virtualHeight = (heightPx / scaleFactor).roundToInt().coerceAtLeast(480)
    }

    fun getCurrentResolution(): Pair<Int, Int> = virtualWidth to virtualHeight

    fun syncClipboardToAndroid(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("CCA X11 Clipboard", text))
    }

    fun readClipboardFromAndroid(): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }
}
