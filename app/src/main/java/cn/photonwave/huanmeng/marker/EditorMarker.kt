package cn.photonwave.huanmeng.marker

import androidx.compose.ui.graphics.Color

/**
 * 一个时间点标记。位置的唯一真值是 positionMs（毫秒），不存像素、不存比例，
 * 这样缩放、裁剪、换屏幕方向后标记都不会飘。
 *
 * 设计见 docs/标记点设计.md。
 */
data class EditorMarker(
    val id: Long,
    val positionMs: Long,
    val label: String = "",
    val color: Color = MarkerColors.Default,
)

object MarkerColors {
    val Default = Color(red = 255, green = 183, blue = 77)
    val Cyan = Color(red = 77, green = 208, blue = 225)
    val Pink = Color(red = 240, green = 98, blue = 146)
}
