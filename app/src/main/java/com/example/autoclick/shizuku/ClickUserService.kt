package com.example.autoclick.shizuku

import android.content.Context
import android.util.Log
import androidx.annotation.Keep

/** Shizuku UserService entry point. This is a Binder implementation, not an Android Service. */
class ClickUserService() : IClickService.Stub() {
    @Keep
    constructor(context: Context) : this() {
        Log.i(TAG, "UserService created with context=$context")
    }

    override fun tap(x: Int, y: Int) {
        val process = Runtime.getRuntime().exec(arrayOf("/system/bin/input", "tap", x.toString(), y.toString()))
        val error = process.errorStream.bufferedReader().use { it.readText() }
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val result = process.waitFor()
        if (result != 0) throw IllegalStateException(error.ifBlank { output }.ifBlank { "input tap exited with $result" })
    }

    fun destroy() {
        Log.i(TAG, "UserService destroyed")
        System.exit(0)
    }

    companion object {
        private const val TAG = "ClickUserService"
    }
}
