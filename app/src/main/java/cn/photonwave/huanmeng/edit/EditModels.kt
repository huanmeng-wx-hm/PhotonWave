package cn.photonwave.huanmeng.edit

/**
 * 选区。全项目时间统一用毫秒 Long，只有绘制时才换算成像素。
 */
data class Selection(val startMs: Long, val endMs: Long) {
    init {
        require(startMs >= 0) { "选区起点不能为负" }
        require(endMs >= startMs) { "选区终点必须不早于起点" }
    }

    val durationMs: Long get() = endMs - startMs

    fun contains(positionMs: Long): Boolean = positionMs in startMs..endMs
}

enum class EffectKind {
    TRIM, FADE_IN, FADE_OUT, VOLUME, SPEED, PITCH, EQ, DENOISE, VOCAL_REMOVE,
}

/**
 * 「某个效果只作用于某一片区域」。
 * 相邻两个标记之间应用效果 = 把 selection 设成两个标记的 positionMs 区间，
 * 效果层不需要为标记另写一套逻辑。
 */
data class RegionEffect(
    val kind: EffectKind,
    val selection: Selection,
    val params: Map<String, String> = emptyMap(),
)

/**
 * 效果后端接口。实现可以是 FFmpeg 命令、平台 MediaCodec 或别的，UI 不感知。
 * TODO v0.3: 接具体实现，输出临时文件后再按选区与原文件拼接。
 */
interface EffectRunner {
    suspend fun apply(sourceUri: String, effect: RegionEffect): Result<String>
}
