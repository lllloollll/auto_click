package com.example.autoclick.model


/**
 * 屏幕选区数据。
 *
 * 所有坐标均为屏幕像素坐标（px），不是 dp。
 */
data class RegionData(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int
        get() = right - left

    val height: Int
        get() = bottom - top

    val centerX: Int
        get() = (left + right) / 2

    val centerY: Int
        get() = (top + bottom) / 2
}
