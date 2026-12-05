package cn.photonwave.huanmeng.marker

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * 标记仓储。接口与存储实现分离：
 * v0.1 用内存 / JSON，v0.3 换 Room 时 UI 层不用改。
 */
interface MarkerRepository {
    fun observe(projectId: String): Flow<List<EditorMarker>>
    suspend fun add(projectId: String, marker: EditorMarker)
    suspend fun rename(projectId: String, id: Long, label: String)
    suspend fun move(projectId: String, id: Long, positionMs: Long)
    suspend fun remove(projectId: String, id: Long)
    suspend fun replaceAll(projectId: String, markers: List<EditorMarker>)
}

/**
 * 内存实现：先把交互跑通用。
 * TODO: JsonMarkerRepository —— 随工程文件持久化，见 docs/标记点设计.md
 * TODO: RoomMarkerRepository —— 标记量大时再换，接口不变
 */
class InMemoryMarkerRepository : MarkerRepository {
    private val store = MutableStateFlow<Map<String, List<EditorMarker>>>(emptyMap())

    override fun observe(projectId: String): Flow<List<EditorMarker>> =
        store.map { map -> map[projectId].orEmpty().sortedBy { it.positionMs } }

    override suspend fun add(projectId: String, marker: EditorMarker) =
        update(projectId) { it + marker }

    override suspend fun rename(projectId: String, id: Long, label: String) =
        update(projectId) { list -> list.map { if (it.id == id) it.copy(label = label) else it } }

    override suspend fun move(projectId: String, id: Long, positionMs: Long) =
        update(projectId) { list ->
            list.map { if (it.id == id) it.copy(positionMs = positionMs.coerceAtLeast(0)) else it }
        }

    override suspend fun remove(projectId: String, id: Long) =
        update(projectId) { list -> list.filterNot { it.id == id } }

    override suspend fun replaceAll(projectId: String, markers: List<EditorMarker>) =
        update(projectId) { markers }

    fun snapshot(projectId: String): List<EditorMarker> = store.value[projectId].orEmpty()

    private fun update(projectId: String, transform: (List<EditorMarker>) -> List<EditorMarker>) {
        store.update { map ->
            val next = transform(map[projectId].orEmpty()).sortedBy { it.positionMs }
            map + (projectId to next)
        }
    }
}
