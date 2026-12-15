package com.example.autoclick.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.View.OnTouchListener
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.math.abs
import com.example.autoclick.model.RegionData
import com.example.autoclick.shizuku.ShizukuManager
import com.example.autoclick.shizuku.ClickUserService
import com.example.autoclick.shizuku.IClickService
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset


class FloatingService : LifecycleService() {
    private val TAG = "FloatingService"
    private lateinit var windowManager: WindowManager

    private var floatingView: View? = null

    private lateinit var windowParams: WindowManager.LayoutParams
    private lateinit var savedStateOwner: FloatingSavedStateOwner
    // 当前选中的区域
    private var selectedRegion: RegionData? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val clickExecutor = Executors.newSingleThreadScheduledExecutor()
    private var clickTask: ScheduledFuture<*>? = null
    private var clickCount = 0
    private var targetCount = 0
    private var running = false
    private var panelError: String? = null
    private var clickSession = 0
    private val regionLabelState = mutableStateOf("尚未选择区域")
    private val clickCountState = mutableIntStateOf(0)
    private val runningState = mutableStateOf(false)
    private val errorState = mutableStateOf<String?>(null)
    @Volatile private var clickBinder: IClickService? = null
    private var userServiceBound = false
    private var pendingIntervalMs: Long? = null
    private var pendingTargetCount = 0
    private var userServiceTimeout: Runnable? = null
    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(this, ClickUserService::class.java))
            .processNameSuffix("click")
            .debuggable(applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
            .version(1)
    }
    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.i(TAG, "Shizuku click UserService connected: $name, binder=${service != null}")
            clickBinder = IClickService.Stub.asInterface(service)
            mainHandler.post {
                userServiceTimeout?.let(mainHandler::removeCallbacks)
                userServiceTimeout = null
                userServiceBound = true
                panelError = null
                errorState.value = null
                refreshPanel()
                val interval = pendingIntervalMs
                if (interval != null && clickBinder != null) {
                    pendingIntervalMs = null
                    startClicking(interval, pendingTargetCount)
                }
            }
        }

        override fun onBindingDied(name: ComponentName?) = onServiceDisconnected(name)

        override fun onNullBinding(name: ComponentName?) {
            userServiceBound = false
            clickBinder = null
            mainHandler.post {
                panelError = "Shizuku 点击服务未能启动，请检查授权并重试"
                errorState.value = panelError
                refreshPanel()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            clickBinder = null
            userServiceBound = false
            mainHandler.post {
                if (running) {
                    errorState.value = "Shizuku 服务已断开"
                    panelError = errorState.value
                    stopClicking()
                }
            }
        }
    }

    // 区域选择窗口
    private var regionSelectionOverlay: RegionSelectionOverlay? = null

    override fun onCreate() {
        super.onCreate()

        startForeground(1001, buildNotification())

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
                    onClose = { stopClicking(); stopSelf() },
                    onExpandedChange = ::setPanelFocusable,
                    onDrag = { dx, dy ->
                        updatePosition(dx, dy)
                    },
                    onRegionClick = { showRegionSelection() },
                    regionLabel = regionLabelState.value,
                    clickCount = clickCountState.intValue,
                    isRunning = runningState.value,
                    errorMessage = errorState.value,
                    onStart = ::startClicking,
                    onStop = { stopClicking() }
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

            // 折叠态不抢占宿主应用焦点；展开态动态移除此标志，输入框才可连接 IME。
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE

            gravity = Gravity.TOP or Gravity.START

            x = 30
            y = 250
        }

        windowManager.addView(
            composeView,
            windowParams
        )
    }

    private fun setPanelFocusable(expanded: Boolean) {
        val view = floatingView ?: return
        if (!view.isAttachedToWindow) return

        windowParams.flags = if (expanded) {
            windowParams.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            windowParams.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        windowManager.updateViewLayout(view, windowParams)
        if (expanded) {
            // 让窗口先成为可聚焦窗口，随后 Compose TextField 的点击才能把焦点交给输入法。
            view.isFocusableInTouchMode = true
            view.requestFocus()
        } else {
            view.clearFocus()
        }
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

    /**
     * 打开区域选择界面
     */
    private fun showRegionSelection() {
        if (regionSelectionOverlay?.isShowing() == true) {
            return
        }

        regionSelectionOverlay = RegionSelectionOverlay(
            context = this,
            lifecycleOwner = this@FloatingService,
            savedStateOwner = savedStateOwner,
            promptPosition = Offset(windowParams.x.toFloat(), windowParams.y.toFloat()),
            onConfirm = { region ->

                selectedRegion = region
                regionLabelState.value = "${region.left}, ${region.top} - ${region.right}, ${region.bottom}"
                refreshPanel()

                Log.i(
                    TAG,
                    """
                区域选择成功：
                left=${region.left}
                top=${region.top}
                right=${region.right}
                bottom=${region.bottom}
                width=${region.width}
                height=${region.height}
                """.trimIndent()
                )

            },
            onCancel = {
                Log.i(
                    "RegionSelection",
                    "取消选择区域"
                )
            }
        )

        regionSelectionOverlay?.show()
    }

    private fun startClicking(intervalMs: Long, requestedCount: Int) {
        if (running) return
        val region = selectedRegion
        if (region == null || region.width <= 0 || region.height <= 0) {
            panelError = "请先选择有效区域"
            errorState.value = panelError
            refreshPanel()
            return
        }
        if (intervalMs < 0L) {
            panelError = "间隔不能小于 0 ms"
            errorState.value = panelError
            refreshPanel()
            return
        }
        if (!ShizukuManager.instance.hasPermission()) {
            panelError = "请先连接 Shizuku 并授予权限"
            errorState.value = panelError
            refreshPanel()
            return
        }
        if (clickBinder == null) {
            if (!userServiceBound) {
                pendingIntervalMs = intervalMs
                pendingTargetCount = requestedCount.coerceAtLeast(0)
                try {
                    Log.i(TAG, "Binding Shizuku click UserService, permission=${ShizukuManager.instance.hasPermission()}")
                    Shizuku.bindUserService(userServiceArgs, userServiceConnection)
                    userServiceBound = true
                    val timeout = Runnable {
                        if (clickBinder == null && pendingIntervalMs != null) {
                            Log.e(TAG, "Timed out waiting for Shizuku click UserService")
                            pendingIntervalMs = null
                            userServiceBound = false
                            panelError = "连接超时：请检查 Shizuku 是否正常运行，或查看应用日志"
                            errorState.value = panelError
                            refreshPanel()
                            try {
                                Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
                            } catch (e: Exception) {
                                Log.w(TAG, "Unbind after connection timeout failed", e)
                            }
                        }
                    }
                    userServiceTimeout = timeout
                    mainHandler.postDelayed(timeout, 10_000L)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to bind Shizuku click service", e)
                    panelError = "连接 Shizuku 点击服务失败：${e.message ?: e.javaClass.simpleName}"
                    errorState.value = panelError
                    refreshPanel()
                    return
                }
            } else {
                pendingIntervalMs = intervalMs
                pendingTargetCount = requestedCount.coerceAtLeast(0)
            }
            panelError = "正在连接 Shizuku 点击服务，连接成功后会自动开始"
            errorState.value = panelError
            refreshPanel()
            return
        }

        panelError = null
        errorState.value = null
        clickCount = 0
        clickCountState.intValue = 0
        targetCount = requestedCount.coerceAtLeast(0)
        running = true
        runningState.value = true
        val session = ++clickSession
        refreshPanel()
        scheduleNextClick(session, region, intervalMs)
    }

    /** 每次点击完成后再安排下一次，避免 Binder 慢于设定间隔时堆积点击任务。 */
    private fun scheduleNextClick(session: Int, region: RegionData, durationMs: Long) {
        if (!running || session != clickSession) return
        val delayMs = when {
            durationMs == 0L -> 0L
            durationMs > 3000L -> Random.nextLong(durationMs, durationMs + 3001L)
            else -> durationMs
        }
        clickTask = clickExecutor.schedule({
            if (!running || session != clickSession) return@schedule
            try {
                val x = Random.nextInt(region.left, region.right)
                val y = Random.nextInt(region.top, region.bottom)
                val binder = clickBinder ?: throw IllegalStateException("Shizuku 服务尚未连接")
                binder.tap(x, y)
                mainHandler.post {
                    if (session != clickSession || !running) return@post
                    clickCount++
                    clickCountState.intValue = clickCount
                    if (targetCount > 0 && clickCount >= targetCount) {
                        stopClicking()
                    } else {
                        refreshPanel()
                        scheduleNextClick(session, region, durationMs)
                    }
                }
            } catch (e: Exception) {
                mainHandler.post {
                    if (session == clickSession) {
                        panelError = "点击失败：${e.message ?: "Shizuku 命令执行异常"}"
                        errorState.value = panelError
                        stopClicking()
                    }
                }
            }
        }, delayMs, TimeUnit.MILLISECONDS)
    }

    private fun stopClicking() {
        clickSession++
        clickTask?.cancel(true)
        clickTask = null
        running = false
        runningState.value = false
        refreshPanel()
    }

    private fun refreshPanel() {
        floatingView?.postInvalidate()
    }

    private fun buildNotification(): android.app.Notification {
        val channelId = "autoclick_running"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(channelId, "自动点击服务", NotificationManager.IMPORTANCE_LOW))
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }.setContentTitle("自动点击器正在运行")
            .setContentText("点击浮窗可管理任务")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        stopClicking()
        clickExecutor.shutdownNow()
        if (userServiceBound) {
            userServiceTimeout?.let(mainHandler::removeCallbacks)
            userServiceTimeout = null
            try {
                Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to stop Shizuku click UserService", e)
            }
            userServiceBound = false
        }
        floatingView?.let { view ->
            if (view.isAttachedToWindow) {
                windowManager.removeView(view)
            }
        }

        floatingView = null
        if (::savedStateOwner.isInitialized){
            savedStateOwner.destroy()
        }
        regionSelectionOverlay?.dismiss()
        regionSelectionOverlay = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent): IBinder? {
        super.onBind(intent)
        return null
    }
}
