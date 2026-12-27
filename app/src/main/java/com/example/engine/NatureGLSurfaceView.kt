package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import kotlin.math.abs

class NatureGLSurfaceView(
    context: Context,
    val renderer: NatureGLRenderer = NatureGLRenderer(),
) : GLSurfaceView(context) {

    var onCalmTap: ((x: Float, y: Float) -> Unit)? = null

    private var downX = 0f
    private var downY = 0f
    private var prevX = 0f
    private var prevY = 0f
    private var totalMove = 0f
    private var isDragging = false

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                prevX = event.x
                prevY = event.y
                totalMove = 0f
                isDragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    val dx = event.x - prevX
                    val dy = event.y - prevY
                    prevX = event.x
                    prevY = event.y
                    totalMove += abs(dx) + abs(dy)
                    val sensitivity = 0.0042f
                    renderer.addTouchDrag(-dx * sensitivity, dy * sensitivity)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                isDragging = false
                if (totalMove < 18f) {
                    onCalmTap?.invoke(downX, downY)
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
