package com.example.autoclick.floating

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FloatingPanel(
    onClose: () -> Unit,
    onExpandedChange: (Boolean) -> Unit,
    onDrag: (Float, Float) -> Unit,
    onRegionClick: () -> Unit,
    regionLabel: String,
    clickCount: Int,
    isRunning: Boolean,
    errorMessage: String?,
    onStart: (intervalMs: Long, targetCount: Int) -> Unit,
    onStop: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var intervalText by remember { mutableStateOf("1000") }
    var targetText by remember { mutableStateOf("0") }

    if (!expanded) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(Color(0xFF2563EB), CircleShape)
                .clickable {
                    expanded = true
                    onExpandedChange(true)
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Mouse, contentDescription = "展开控制面板", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    } else {
        Column(modifier = Modifier.width(280.dp).background(Color.White, RoundedCornerShape(16.dp))) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF2563EB), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("自动点击器", color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    expanded = false
                    onExpandedChange(false)
                }) { Icon(Icons.Default.Remove, contentDescription = "收起", tint = Color.White) }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White) }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                CounterItem("已点击次数", clickCount.toString())
                CounterItem("目标次数", targetText.toIntOrNull()?.takeIf { it > 0 }?.toString() ?: "不限")
            }
            HorizontalDivider()

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("点击区域", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(regionLabel, color = Color.Gray, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter(Char::isDigit).take(7) },
                        modifier = Modifier.weight(1f),
                        label = { Text("间隔 (ms)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit).take(9) },
                        modifier = Modifier.weight(1f),
                        label = { Text("次数 (0=不限)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                errorMessage?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRegionClick, modifier = Modifier.weight(1f), enabled = !isRunning) { Text("选择区域") }
                Button(
                    onClick = {
                        if (isRunning) onStop()
                        else onStart(intervalText.toLongOrNull() ?: 0L, targetText.toIntOrNull() ?: 0)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                    Text(if (isRunning) "停止" else "开始")
                }
            }
        }
    }
}

@Composable
private fun CounterItem(title: String, count: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count, fontSize = 24.sp, color = Color(0xFF2563EB))
        Text(title, fontSize = 12.sp, color = Color.Gray)
    }
}
