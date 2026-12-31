package com.cca.app.x11

import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

/**
 * Translates mobile touch gestures into X11 pointer, scroll, and zoom events:
 * - Single-finger tap -> Left click
 * - Long-press -> Right click
 * - Single-finger drag -> Pointer move / drag
 * - Two-finger drag -> Smooth X11 wheel scroll
 * - Pinch -> Zoom (Ctrl + Scroll)
 */
class TouchGestureController(
    view: View,
    private val onPointerMove: (x: Float, y: Float) -> Unit,
    private val onLeftClick: (x: Float, y: Float) -> Unit,
    private val onRightClick: (x: Float, y: Float) -> Unit,
    private val onScroll: (dx: Float, dy: Float) -> Unit,
    private val onZoom: (scaleFactor: Float) -> Unit
) {
    private var lastTwoFingerY = 0f

    private val gestureDetector = GestureDetector(view.context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            onLeftClick(e.x, e.y)
            return true
        }

        override fun onLongPress(e: MotionEvent) {
            onRightClick(e.x, e.y)
        }

        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float
        ): Boolean {
            if (e2.pointerCount == 1) {
                onPointerMove(e2.x, e2.y)
            }
            return true
        }
    })

    private val scaleDetector = ScaleGestureDetector(view.context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            onZoom(detector.scaleFactor)
            return true
        }
    })

    fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        if (event.pointerCount == 2) {
            val avgY = (event.getY(0) + event.getY(1)) / 2f
            when (event.actionMasked) {
                MotionEvent.ACTION_POINTER_DOWN -> lastTwoFingerY = avgY
                MotionEvent.ACTION_MOVE -> {
                    val dy = avgY - lastTwoFingerY
                    if (kotlin.math.abs(dy) > 4f) {
                        onScroll(0f, dy)
                        lastTwoFingerY = avgY
                    }
                }
            }
        }
        return true
    }
}
