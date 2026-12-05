package cn.photonwave.huanmeng.ui.waveform

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import cn.photonwave.huanmeng.edit.Selection
import cn.photonwave.huanmeng.marker.EditorMarker
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * 波形数据：envelope 是降采样后的 0f..1f 振幅包络，durationMs 是总时长。
 * TODO v0.1: 由 audio 包用 MediaExtractor + MediaCodec 解码真实填充。
 */
data class WaveformData(
    val durationMs: Long,
    val envelope: FloatArray,
)

// ---- 全项目唯一的时间↔像素换算。布局宽为 0 或时长为 0 时返回 0，不抛异常。 ----
internal fun msToX(ms: Long, widthPx: Float, durationMs: Long): Float =
    if (durationMs <= 0L || widthPx <= 0f) 0f
    else (ms.toFloat() / durationMs) * widthPx

internal fun xToMs(x: Float, widthPx: Float, durationMs: Long): Long =
    if (durationMs <= 0L || widthPx <= 0f) 0L
    else ((x / widthPx) * durationMs).roundToLong().coerceIn(0, durationMs)

/** 命中测试：取像素距离 ≤ radiusPx 里最近的标记。 */
fun findMarkerAt(
    markers: List<EditorMarker>,
    tapX: Float,
    widthPx: Float,
    durationMs: Long,
    radiusPx: Float = 24f,
): EditorMarker? = markers
    .map { it to abs(msToX(it.positionMs, widthPx, durationMs) - tapX) }
    .filter { (_, d) -> d <= radiusPx }
    .minByOrNull { (_, d) -> d }
    ?.first

/**
 * 波形视图契约草案。
 * 绘制顺序：波形 → 选区蒙层 → 标记 → 播放头；标记不被蒙层盖住。
 * 手势优先级：选区手柄拖拽 > 标记 tap / 空白 tap 移动播放头。
 *
 * 注意：手势闭包里每次都读当前 size.width，不捕获首次测量值，
 * 否则旋转屏后拖拽位置会整体偏移。
 */
@Composable
fun WaveformView(
    waveform: WaveformData,
    selection: Selection?,
    markers: List<EditorMarker>,
    playheadMs: Long,
    onSelectionChange: (startMs: Long, endMs: Long) -> Unit,
    onMarkerClick: (positionMs: Long) -> Unit,
    onSeek: (positionMs: Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var activeHandle by remember { mutableFloatStateOf(-1f) }
    val curSelection = rememberUpdatedState(selection)
    val curMarkers = rememberUpdatedState(markers)
    val curOnChange = rememberUpdatedState(onSelectionChange)
    val curOnMarkerClick = rememberUpdatedState(onMarkerClick)
    val curOnSeek = rememberUpdatedState(onSeek)
    val measurer: TextMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp)
            .pointerInput(waveform) {
                fun toMs(x: Float) = xToMs(x, size.width.toFloat(), waveform.durationMs)
                fun toX(ms: Long) = msToX(ms, size.width.toFloat(), waveform.durationMs)

                detectHorizontalDragGestures(
                    onDragStart = { pos ->
                        val sel = curSelection.value
                        val start = sel?.startMs ?: 0L
                        val end = sel?.endMs ?: 0L
                        activeHandle = if (abs(pos.x - toX(start)) <= abs(pos.x - toX(end))) 0f else 1f
                    },
                    onDragEnd = { activeHandle = -1f },
                ) { change, _ ->
                    val ms = toMs(change.position.x)
                    val sel = curSelection.value
                    if (sel == null) {
                        curOnChange.value(ms, ms)
                    } else if (activeHandle == 0f) {
                        curOnChange.value(ms.coerceAtMost(sel.endMs), sel.endMs)
                    } else {
                        curOnChange.value(sel.startMs, ms.coerceAtLeast(sel.startMs))
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val hit = findMarkerAt(
                        curMarkers.value, pos.x, size.width.toFloat(), waveform.durationMs,
                    )
                    if (hit != null) curOnMarkerClick.value(hit.positionMs)
                    else curOnSeek.value(xToMs(pos.x, size.width.toFloat(), waveform.durationMs))
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val duration = waveform.durationMs

        // 1) 波形
        val env = waveform.envelope
        if (env.isNotEmpty() && w > 0f) {
            val step = w / env.size
            env.forEachIndexed { i, amp ->
                val x = i * step
                val a = amp.coerceIn(0f, 1f) * (h / 2f * 0.9f)
                drawLine(
                    color = Color(0xFF4DD0E1),
                    start = Offset(x, midY - a),
                    end = Offset(x, midY + a),
                    strokeWidth = step.coerceIn(1f, 3f),
                )
            }
        }

        // 2) 选区蒙层
        curSelection.value?.let { sel ->
            val left = msToX(sel.startMs, w, duration)
            val right = msToX(sel.endMs, w, duration)
            drawRect(
                color = Color(0x33FFB74D),
                topLeft = Offset(left, 0f),
                size = androidx.compose.ui.geometry.Size(right - left, h),
            )
        }

        // 3) 标记（不被选区蒙层盖住）
        drawEditorMarkers(curMarkers.value, w, duration, measurer)

        // 4) 播放头
        val px = msToX(playheadMs, w, duration)
        drawLine(
            color = Color(0xFFF06292),
            start = Offset(px, 0f),
            end = Offset(px, h),
            strokeWidth = 2.dp.toPx(),
        )
    }
}

/** 竖线 + 顶部三角旗 + 标签。越界标记不画但不删（工程可能被裁剪过）。 */
private fun DrawScope.drawEditorMarkers(
    markers: List<EditorMarker>,
    widthPx: Float,
    durationMs: Long,
    measurer: TextMeasurer,
) {
    val flag = 10.dp.toPx()
    val stroke = 2.dp.toPx()
    markers.forEach { marker ->
        if (marker.positionMs > durationMs) return@forEach
        val x = msToX(marker.positionMs, widthPx, durationMs)

        drawLine(
            color = marker.color,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = stroke,
        )
        drawPath(
            path = Path().apply {
                moveTo(x, 0f)
                lineTo(x + flag, 0f)
                lineTo(x, flag)
                close()
            },
            color = marker.color,
        )
        if (marker.label.isNotEmpty()) {
            drawText(
                textMeasurer = measurer,
                text = marker.label,
                topLeft = Offset(x + 4.dp.toPx(), flag + 2.dp.toPx()),
            )
        }
    }
}

/* TODO v0.2 接入清单
 * 1. EditorViewModel 维护 markers / selection / playheadMs，注入 MarkerRepository
 * 2. 传输栏「＋标记」→ add(EditorMarker(System.currentTimeMillis(), playheadMs, "标记 N"))
 * 3. onMarkerClick → seek(positionMs)
 * 4. 「选中相邻标记区间」→ onSelectionChange(prev.positionMs, next.positionMs)
 * 5. JsonMarkerRepository 落盘，保证杀进程重开标记还在
 * 详见 docs/标记点设计.md
 */
