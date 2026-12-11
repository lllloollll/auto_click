package com.example.autoclick.shizuku

import android.content.pm.PackageManager
import android.util.Log
import rikka.shizuku.Shizuku
import rikka.shizuku.Shizuku.OnBinderDeadListener
import rikka.shizuku.Shizuku.OnBinderReceivedListener
import rikka.shizuku.Shizuku.OnRequestPermissionResultListener
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.Volatile

/**
 *  @ProjectName:   AutoClick
 *      @Package:   com.example.autoclick.shizuku
 *    @ClassName:   ShizukuManager
 *  @Description:   kotlin类作用描述
 *       @Author:   毛毛虫
 *   @CreateDate:   2026/12/11
 *   @UpdateUser:   更新者
 *   @UpdateDate:   18:15
 * @UpdateRemark:   更新说明
 *      @Version:   1.0
 */


class ShizukuManager private constructor() {
    private var currentState: ShizukuState? = ShizukuState.DISCONNECTED

    private val callbacks = CopyOnWriteArrayList<ShizukuCallback>()

    private var initialized = false

    /**
     * Binder 连接成功
     */
    private val binderReceivedListener = OnBinderReceivedListener {
        Log.i(TAG, "Shizuku Binder connected")
        refreshState()
    }

    /**
     * Binder 断开
     */
    private val binderDeadListener = OnBinderDeadListener {
        Log.w(TAG, "Shizuku Binder disconnected")
        updateState(ShizukuState.DISCONNECTED)
    }

    /**
     * 权限申请结果
     */
    private val permissionResultListener =
        OnRequestPermissionResultListener { requestCode: Int, grantResult: Int ->
            if (requestCode != REQUEST_CODE) {
                return@OnRequestPermissionResultListener
            }
            val granted =
                grantResult == PackageManager.PERMISSION_GRANTED

            Log.i(TAG, "Permission result: " + granted)

            refreshState()
            for (callback in callbacks) {
                callback.onPermissionResult(granted)
            }
        }

    /**
     * 初始化 Shizuku 监听
     */
    @Synchronized fun init() {
        if (initialized) {
            return
        }

        initialized = true

        Shizuku.addBinderReceivedListenerSticky(
            binderReceivedListener
        )

        Shizuku.addBinderDeadListener(
            binderDeadListener
        )

        Shizuku.addRequestPermissionResultListener(
            permissionResultListener
        )

        refreshState()

        Log.i(TAG, "ShizukuManager initialized")
    }

    /**
     * 检查 Binder 是否已连接
     */
    fun isConnected(): Boolean {
        return Shizuku.pingBinder()
    }

    /**
     * 检查是否已经获得授权
     */
    fun hasPermission(): Boolean {
        if (!isConnected()) {
            return false
        }

        try {
            return (Shizuku.checkSelfPermission()
                    == PackageManager.PERMISSION_GRANTED)
        } catch (e: Exception) {
            Log.e(TAG, "Check permission failed", e)
            return false
        }
    }

    /**
     * 请求 Shizuku 授权
     */
    fun requestPermission() {
        if (!isConnected()) {
            Log.w(TAG, "Shizuku is not connected")
            return
        }

        if (hasPermission()) {
            Log.i(TAG, "Permission already granted")
            refreshState()
            return
        }

        try {
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (e: Exception) {
            Log.e(TAG, "Request permission failed", e)
            updateState(ShizukuState.ERROR)
        }
    }

    /**
     * 刷新状态
     */
    fun refreshState() {
        if (!isConnected()) {
            updateState(ShizukuState.DISCONNECTED)
            return
        }

        if (hasPermission()) {
            updateState(ShizukuState.AUTHORIZED)
        } else {
            updateState(ShizukuState.CONNECTED)
        }
    }

    /**
     * 获取当前状态
     */
    fun getState(): ShizukuState? {
        return currentState
    }

    /**
     * 更新状态并通知监听者
     */
    private fun updateState(state: ShizukuState?) {
        if (currentState == state) {
            return
        }

        currentState = state

        Log.i(TAG, "State changed: " + state)

        for (callback in callbacks) {
            callback.onStateChanged(state!!)
        }
    }

    /**
     * 注册状态监听
     */
    fun addCallback(callback: ShizukuCallback?) {
        if (callback == null) {
            return
        }

        callbacks.addIfAbsent(callback)

        // 立即返回当前状态
        callback.onStateChanged(currentState!!)
    }

    /**
     * 移除状态监听
     */
    fun removeCallback(callback: ShizukuCallback?) {
        callbacks.remove(callback)
    }

    /**
     * 释放资源
     */
    @Synchronized fun release() {
        if (!initialized) {
            return
        }

        Shizuku.removeBinderReceivedListener(
            binderReceivedListener
        )

        Shizuku.removeBinderDeadListener(
            binderDeadListener
        )

        Shizuku.removeRequestPermissionResultListener(
            permissionResultListener
        )

        callbacks.clear()

        initialized = false

        currentState = ShizukuState.DISCONNECTED

        Log.i(TAG, "ShizukuManager released")
    }

    companion object {
        private const val TAG = "ShizukuManager"

        private const val REQUEST_CODE = 1001

        val instance: ShizukuManager = ShizukuManager()
    }
}
