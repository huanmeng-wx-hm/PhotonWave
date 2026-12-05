package cn.photonwave.huanmeng.export

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 导出约定：只写公共目录，绝不写 Android/data/ 下的应用私有目录。
 * 私有目录在 Android 11+ 文件管理器里翻不到，卸载 App 还会被系统一起清空。
 */
object ExportTarget {
    const val PUBLIC_DIR = "Music/PhotonWave"
    const val RELATIVE_PATH = "Music/PhotonWave"

    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    fun buildFileName(projectName: String, extension: String = "wav"): String {
        val safe = projectName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").ifEmpty { "未命名工程" }
        return "${safe}_${LocalDateTime.now().format(stamp)}.$extension"
    }
}

/**
 * TODO v0.3: 用 MediaStore.Audio.Media 写入 RELATIVE_PATH，
 * Android 10+ 不拼绝对路径；写完发一个「已保存到 Music/PhotonWave」的提示。
 */
interface Exporter {
    suspend fun export(sourceUri: String, displayName: String): Result<String>
}
