package com.example.autoclick.floating

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.math.abs


class FloatingService : LifecycleService() {
    private lateinit var windowManager: WindowManager

    private var floatingView: View? = null

    private lateinit var windowParams: WindowManager.LayoutParams
    private lateinit var savedStateOwner: FloatingSavedStateOwner

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        savedStateOwner = FloatingSavedStateOwner()
        createFloatingWindow()
    }

    private fun createFloatingWindow() {
        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@FloatingService)
            setViewTreeSavedStateRegistryOwner(savedStateOwner)
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnDetachedFromWindow
            )
            setContent {
                FloatingPanel(
                    onClose = {
                        stopSelf()
                    },
                    onDrag = { dx, dy ->
                        updatePosition(dx, dy)
                    }
                )
            }
        }

        floatingView = composeView

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        windowParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {

            gravity = Gravity.TOP or Gravity.START

            x = 30
            y = 250
        }

        windowManager.addView(
            composeView,
            windowParams
        )
    }

    private fun updatePosition(dx: Float, dy: Float) {

        windowParams.x += dx.toInt()
        windowParams.y += dy.toInt()

        floatingView?.let {
            windowManager.updateViewLayout(
                it,
                windowParams
            )
        }
    }


    private fun enableDrag(view: View) {
        view.setOnTouchListener(object : OnTouchListener {
            private var startX = 0
            private var startY = 0

            private var downX = 0f
            private var downY = 0f

            private var moved = false

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.getAction()) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = windowParams.x
                        startY = windowParams.y

                        downX = event.getRawX()
                        downY = event.getRawY()

                        moved = false

                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.getRawX() - downX
                        val dy = event.getRawY() - downY

                        if (abs(dx) > 5 || abs(dy) > 5) {
                            moved = true
                        }

                        if (moved) {
                            windowParams.x = startX + dx.toInt()
                            windowParams.y = startY + dy.toInt()

                            windowManager.updateViewLayout(
                                floatingView,
                                windowParams
                            )
                        }

                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) {
                            // TODO: 展开控制面板
                        }

                        return true
                    }
                }

                return false
            }
        })
    }

    override fun onDestroy() {
        floatingView?.let { view ->
            if (view.isAttachedToWindow) {
                windowManager.removeView(view)
            }
        }

        floatingView = null
        if (::savedStateOwner.isInitialized){
            savedStateOwner.destroy()
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
}