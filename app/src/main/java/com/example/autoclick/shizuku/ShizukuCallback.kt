package com.example.autoclick.shizuku

interface ShizukuCallback {
    /**
     * Shizuku 状态变化
     */
    fun onStateChanged(state: ShizukuState)

    /**
     * 权限申请结果
     */
    fun onPermissionResult(granted: Boolean) {
    }
}