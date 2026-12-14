package com.example.autoclick.floating

/**
 *  @ProjectName:   AutoClick
 *      @Package:   com.example.autoclick.floating
 *    @ClassName:   FloatingPanel
 *  @Description:   kotlin类作用描述
 *       @Author:   毛毛虫
 *   @CreateDate:   2026/12/14
 *   @UpdateUser:   更新者
 *   @UpdateDate:   16:59
 * @UpdateRemark:   更新说明
 *      @Version:   1.0
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FloatingPanel(
    onClose: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onRegionClick:()-> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    if (!expanded) {

        Box(
            modifier = Modifier
                .size(56.dp)
                .background(
                    Color(0xFF2563EB),
                    CircleShape
                )
                .clickable {
                    expanded = true
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDrag(
                            dragAmount.x,
                            dragAmount.y
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {

            Icon(
                imageVector = Icons.Default.Mouse,
                contentDescription = "展开控制面板",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }

    } else {

        Column(
            modifier = Modifier
                .width(260.dp)
                .background(
                    Color.White,
                    RoundedCornerShape(16.dp)
                )
        ) {

            // 标题栏：支持拖动
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Color(0xFF2563EB),
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp
                        )
                    )
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDrag(
                                dragAmount.x,
                                dragAmount.y
                            )
                        }
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = "自动点击器",
                    color = Color.White,
                    fontSize = 16.sp,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        expanded = false
                    }
                ) {
                    Icon(
                        Icons.Default.Remove,
                        contentDescription = "收起",
                        tint = Color.White
                    )
                }

                IconButton(
                    onClick = onClose
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = Color.White
                    )
                }
            }

            // 点击次数
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                CounterItem(
                    title = "已点击次数",
                    count = "0"
                )

                CounterItem(
                    title = "目标次数",
                    count = "100"
                )
            }

            HorizontalDivider()

            // 点击区域
            Column(
                modifier = Modifier.padding(16.dp)
            ) {

                Text(
                    text = "点击区域",
                    style = MaterialTheme.typography.titleSmall
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "尚未选择区域",
                    color = Color.Gray,
                    fontSize = 13.sp
                )
            }

            // 操作按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 16.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                OutlinedButton(
                    onClick = {
                        onRegionClick()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("选择区域")
                }

                Button(
                    onClick = {
                        // 后续接入任务控制
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Text("开始")
                }
            }
        }
    }
}

@Composable
private fun CounterItem(
    title: String,
    count: String
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = count,
            fontSize = 24.sp,
            color = Color(0xFF2563EB)
        )

        Text(
            text = title,
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}