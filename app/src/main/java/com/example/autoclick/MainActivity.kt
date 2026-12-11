package com.example.autoclick

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.autoclick.shizuku.ShizukuCallback
import com.example.autoclick.shizuku.ShizukuManager
import com.example.autoclick.shizuku.ShizukuState
import com.example.autoclick.ui.theme.AutoClickTheme


class MainActivity : ComponentActivity() {
    private val TAG = "MainActivity"
    private val shizukuManager: ShizukuManager = ShizukuManager.instance

    private val shizukuCallback: ShizukuCallback = object : ShizukuCallback {
        override fun onStateChanged(state: ShizukuState) {
            Log.i(TAG, "Shizuku state: " + state)

            when (state) {
                ShizukuState.DISCONNECTED -> {}
                ShizukuState.CONNECTED -> {}
                ShizukuState.AUTHORIZED -> {}
                ShizukuState.ERROR -> {}
                else -> {}
            }
        }

        override fun onPermissionResult(granted: Boolean) {
            if (granted) {
                Log.i(TAG, "Shizuku permission granted")
            } else {
                Log.w(TAG, "Shizuku permission denied")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoClickTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier
                            .padding(innerPadding)
                            .clickable { connectShizuku() }
                    )
                }
            }
        }
    }

    protected override fun onStart() {
        super.onStart()

        shizukuManager.addCallback(shizukuCallback)
    }

    protected override fun onStop() {
        super.onStop()

        shizukuManager.removeCallback(shizukuCallback)
    }

    private fun connectShizuku() {
        if (!shizukuManager.isConnected()) {
            Log.w(TAG, "Please start Shizuku first")
            return
        }

        if (!shizukuManager.hasPermission()) {
            shizukuManager.requestPermission()
            return
        }

        Log.i(TAG, "Shizuku ready")
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AutoClickTheme {
        Greeting("Android")
    }
}