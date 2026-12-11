package com.example.autoclick.shizuku

enum class ShizukuState {
    /** Shizuku 服务未连接 */
    DISCONNECTED,

    /** Shizuku Binder 已连接，但尚未获得授权 */
    CONNECTED,

    /** 已获得 Shizuku 授权 */
    AUTHORIZED,

    /** Shizuku 服务连接异常 */
    ERROR
}