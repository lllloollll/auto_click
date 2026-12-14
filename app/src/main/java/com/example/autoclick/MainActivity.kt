package com.example.autoclick

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.autoclick.floating.FloatingService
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
                    Column {
                        Greeting(
                            name = "Android",
                            modifier = Modifier
                                .padding(innerPadding)
                                .clickable { connectShizuku() }
                        )

                        Button(onClick = { checkOverlayPermission() }, content = { Text("Start") })
                    }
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

    private  val REQUEST_OVERLAY: Int = 1001

    private fun checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
                )

                startActivityForResult(intent, REQUEST_OVERLAY)
            } else {
                startFloatingService()
            }
        } else {
            startFloatingService()
        }
    }

    private fun startFloatingService() {
        val intent: Intent = Intent(this, FloatingService::class.java)

        startService(intent)
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_OVERLAY) {
            if (Settings.canDrawOverlays(this)) {
                startFloatingService()
            }
        }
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