package com.example.autoclick.floating

/**
 *  @ProjectName:   AutoClick
 *      @Package:   com.example.autoclick.floating
 *    @ClassName:   RegionSelectionOverlay
 *  @Description:   kotlin类作用描述
 *       @Author:   毛毛虫
 *   @CreateDate:   2026/12/14
 *   @UpdateUser:   更新者
 *   @UpdateDate:   18:14
 * @UpdateRemark:   更新说明
 *      @Version:   1.0
 */

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.autoclick.model.RegionData

class RegionSelectionOverlay(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val savedStateOwner: SavedStateRegistryOwner,
    private val promptPosition: Offset,
    private val onConfirm: (RegionData) -> Unit,
    private val onCancel: () -> Unit
) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var composeView: ComposeView? = null

    private var showing = false

    fun show() {
        if (showing) return

        val view = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(savedStateOwner)

            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnDetachedFromWindow
            )

            setContent {
                // 根 View 的屏幕坐标作为 Canvas 坐标原点
                val origin = IntArray(2)
                getLocationOnScreen(origin)

                RegionSelectionView(
                    screenOrigin = Offset(
                        x = origin[0].toFloat(),
                        y = origin[1].toFloat()
                    ),
                    promptPosition = promptPosition,
                    onConfirm = { region ->
                        dismiss()
                        onConfirm(region)
                    },
                    onCancel = {
                        dismiss()
                        onCancel()
                    }
                )
            }
        }

        val flags =
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }

        composeView = view

        windowManager.addView(view, params)

        showing = true
    }

    fun dismiss() {
        val view = composeView ?: return

        try {
            windowManager.removeView(view)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        composeView = null
        showing = false
    }

    fun isShowing(): Boolean = showing
}
