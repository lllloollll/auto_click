package com.example.autoclick.floating

/**
 *  @ProjectName:   AutoClick
 *      @Package:   com.example.autoclick.floating
 *    @ClassName:   RegionSelectionView
 *  @Description:   kotlin类作用描述
 *       @Author:   毛毛虫
 *   @CreateDate:   2026/12/14
 *   @UpdateUser:   更新者
 *   @UpdateDate:   18:13
 * @UpdateRemark:   更新说明
 *      @Version:   1.0
 */


import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import com.example.autoclick.model.RegionData

@Composable
fun RegionSelectionView(
    screenOrigin: Offset,
    onConfirm: (RegionData) -> Unit,
    onCancel: () -> Unit
) {
    var startPoint by remember { mutableStateOf<Offset?>(null) }
    var endPoint by remember { mutableStateOf<Offset?>(null) }

    val selected = remember(startPoint, endPoint) {
        val start = startPoint
        val end = endPoint

        if (start == null || end == null) {
            null
        } else {
            val left = min(start.x, end.x)
            val top = min(start.y, end.y)
            val right = max(start.x, end.x)
            val bottom = max(start.y, end.y)

            RegionData(
                left = (left + screenOrigin.x).roundToInt(),
                top = (top + screenOrigin.y).roundToInt(),
                right = (right + screenOrigin.x).roundToInt(),
                bottom = (bottom + screenOrigin.y).roundToInt()
            )
        }
    }

    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize()) {

        // 1. 全屏选区绘制层
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            startPoint = offset
                            endPoint = offset
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            endPoint = (endPoint ?: change.position) + dragAmount
                        },
                        onDragEnd = {
                            // 保留当前选区，等待用户确认
                        },
                        onDragCancel = {
                            startPoint = null
                            endPoint = null
                        }
                    )
                }
        ) {
            // 全屏半透明遮罩
            drawRect(
                color = Color(0x99000000)
            )

            val start = startPoint
            val end = endPoint

            if (start != null && end != null) {
                val left = min(start.x, end.x)
                val top = min(start.y, end.y)
                val right = max(start.x, end.x)
                val bottom = max(start.y, end.y)

                val rectSize = Size(
                    width = right - left,
                    height = bottom - top
                )

                // 选区内部半透明蓝色
                drawRect(
                    color = Color(0x334DA3FF),
                    topLeft = Offset(left, top),
                    size = rectSize
                )

                // 选区边框
                drawRect(
                    color = Color(0xFF4DA3FF),
                    topLeft = Offset(left, top),
                    size = rectSize,
                    style = Stroke(width = with(density) { 2.dp.toPx() })
                )
            }
        }

        // 2. 顶部操作提示
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xDD222222)
        ) {
            Text(
                text = "拖动手指，框选需要点击的区域",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier.padding(
                    horizontal = 18.dp,
                    vertical = 12.dp
                )
            )
        }

        // 3. 底部操作栏
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xEE222222)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (selected != null) {
                    Text(
                        text = "左上角：(${selected.left}, ${selected.top})",
                        color = Color.White,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "右下角：(${selected.right}, ${selected.bottom})",
                        color = Color.White,
                        fontSize = 13.sp
                    )

                    Text(
                        text = "区域大小：${selected.width} × ${selected.height}",
                        color = Color(0xFF4DA3FF),
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = "尚未选择区域",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("取消", color = Color.White)
                    }

                    Button(
                        onClick = {
                            selected?.let(onConfirm)
                        },
                        enabled = selected != null &&
                                selected.width >= 10 &&
                                selected.height >= 10,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3488F5)
                        )
                    ) {
                        Text("确认选择")
                    }
                }
            }
        }
    }
}
