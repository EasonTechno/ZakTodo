package com.zaktodo.shared.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zaktodo.shared.domain.RecurrenceEngine
import com.zaktodo.shared.domain.ZakDates
import com.zaktodo.shared.model.AppSettings
import com.zaktodo.shared.model.AuthRequest
import com.zaktodo.shared.model.AuthResponse
import com.zaktodo.shared.model.BackupFile
import com.zaktodo.shared.model.ChangeSet
import com.zaktodo.shared.model.Priority
import com.zaktodo.shared.model.Project
import com.zaktodo.shared.model.Recurrence
import com.zaktodo.shared.model.Subtask
import com.zaktodo.shared.model.SyncRequest
import com.zaktodo.shared.model.SyncResponse
import com.zaktodo.shared.model.Tag
import com.zaktodo.shared.model.Task
import com.zaktodo.shared.model.ThemeMode
import com.zaktodo.shared.platform.ZakPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class SyncStatus { IDLE, SYNCING, SUCCESS, ERROR }

@Serializable
private data class PurgedIds(
    val tasks: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
)

/**
 * 应用数据仓库（local-first）：
 * - 所有增删改先写本地 SQLite（dirty 标记），界面立即响应；
 * - 同步时把 dirty 记录推送到 zaktodo-server（/api/v2/sync，LWW 合并），再以服务端完整数据集回填本地；
 * - 无演示数据，首次启动为空库。
 */
class ZakStore(
    private val db: LocalDatabase,
    val platform: ZakPlatform,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val tasks = mutableStateListOf<Task>()
    val projects = mutableStateListOf<Project>()
    val tags = mutableStateListOf<Tag>()

    var settings by mutableStateOf(AppSettings())
        private set

    var loaded by mutableStateOf(false)
        private set

    var syncStatus by mutableStateOf(SyncStatus.IDLE)
        private set

    var syncMessage by mutableStateOf<String?>(null)
        private set

    var lastSyncError by mutableStateOf<String?>(null)
        private set

    private val dirtyTasks = mutableSetOf<String>()
    private val dirtyProjects = mutableSetOf<String>()
    private val dirtyTags = mutableSetOf<String>()

    private val purgedTasks = mutableSetOf<String>()
    private val purgedProjects = mutableSetOf<String>()
    private val purgedTags = mutableSetOf<String>()

    init {
        loadLocal()
    }

    // ───────────────────────── 本地加载与持久化 ─────────────────────────

    private fun loadLocal() {
        tasks.clear(); projects.clear(); tags.clear()
        dirtyTasks.clear(); dirtyProjects.clear(); dirtyTags.clear()
        db.loadAll(LocalDatabase.TASKS).forEach { row ->
            runCatching { json.decodeFromString<Task>(row.payload) }.getOrNull()?.let { tasks += it }
            if (row.dirty) dirtyTasks += row.id
        }
        db.loadAll(LocalDatabase.PROJECTS).forEach { row ->
            runCatching { json.decodeFromString<Project>(row.payload) }.getOrNull()?.let { projects += it }
            if (row.dirty) dirtyProjects += row.id
        }
        db.loadAll(LocalDatabase.TAGS).forEach { row ->
            runCatching { json.decodeFromString<Tag>(row.payload) }.getOrNull()?.let { tags += it }
            if (row.dirty) dirtyTags += row.id
        }
        settings = db.kvGet(KEY_SETTINGS)?.let { runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull() } ?: AppSettings()
        if (settings.serverUrl.isBlank()) settings = settings.copy(serverUrl = platform.defaultServerUrl)
        db.kvGet(KEY_PURGED)?.let { raw ->
            runCatching { json.decodeFromString<PurgedIds>(raw) }.getOrNull()?.let { p ->
                purgedTasks += p.tasks; purgedProjects += p.projects; purgedTags += p.tags
            }
        }
        loaded = true
        rescheduleReminders()
    }

    private fun persistSettings() {
        db.kvPut(KEY_SETTINGS, json.encodeToString(settings))
    }

    private fun persistPurged() {
        db.kvPut(KEY_PURGED, json.encodeToString(PurgedIds(purgedTasks.toList(), purgedProjects.toList(), purgedTags.toList())))
    }

    private fun saveTask(task: Task, dirty: Boolean = true) {
        val idx = tasks.indexOfFirst { it.id == task.id }
        if (idx >= 0) tasks[idx] = task else tasks += task
        db.put(LocalDatabase.TASKS, task.id, json.encodeToString(task), dirty)
        if (dirty) dirtyTasks += task.id else dirtyTasks -= task.id
    }

    private fun saveProject(project: Project, dirty: Boolean = true) {
        val idx = projects.indexOfFirst { it.id == project.id }
        if (idx >= 0) projects[idx] = project else projects += project
        db.put(LocalDatabase.PROJECTS, project.id, json.encodeToString(project), dirty)
        if (dirty) dirtyProjects += project.id else dirtyProjects -= project.id
    }

    private fun saveTag(tag: Tag, dirty: Boolean = true) {
        val idx = tags.indexOfFirst { it.id == tag.id }
        if (idx >= 0) tags[idx] = tag else tags += tag
        db.put(LocalDatabase.TAGS, tag.id, json.encodeToString(tag), dirty)
        if (dirty) dirtyTags += tag.id else dirtyTags -= tag.id
    }

    private fun rescheduleReminders() {
        runCatching { platform.rescheduleReminders(tasks.filter { it.deletedAt == null && !it.completed }, settings.notificationsEnabled) }
    }

    // ───────────────────────── 查询辅助 ─────────────────────────

    val activeProjects: List<Project> get() = projects.filter { it.deletedAt == null }.sortedBy { it.sortOrder }
    val activeTags: List<Tag> get() = tags.filter { it.deletedAt == null }.sortedBy { it.name.lowercase() }

    fun projectById(id: String?): Project? = if (id == null) null else projects.firstOrNull { it.id == id && it.deletedAt == null }
    fun tagById(id: String): Tag? = tags.firstOrNull { it.id == id && it.deletedAt == null }
    fun taskById(id: String?): Task? = if (id == null) null else tasks.firstOrNull { it.id == id }

    fun projectName(id: String?): String = projectById(id)?.name ?: "收件箱"
    fun tagName(id: String): String = tagById(id)?.name ?: ""

    private fun nextTaskSortOrder(projectId: String?): Double =
        (tasks.filter { it.projectId == projectId && it.deletedAt == null }.maxOfOrNull { it.sortOrder } ?: 0.0) + 1.0

    private fun nextProjectSortOrder(): Double = (projects.maxOfOrNull { it.sortOrder } ?: 0.0) + 1.0

    // ───────────────────────── 任务 CRUD ─────────────────────────

    fun createTask(task: Task): Task {
        val now = ZakDates.now()
        val t = task.copy(
            id = task.id.ifBlank { ZakDates.newId() },
            createdAt = now,
            updatedAt = now,
            sortOrder = if (task.sortOrder == 0.0) nextTaskSortOrder(task.projectId) else task.sortOrder,
        )
        saveTask(t)
        rescheduleReminders()
        return t
    }

    fun updateTask(task: Task): Task {
        val t = task.copy(updatedAt = ZakDates.now())
        saveTask(t)
        rescheduleReminders()
        return t
    }

    /** 完成/取消完成；完成重复任务时自动生成下一次任务（新 id、子任务重置、截止/提醒顺延）。 */
    fun setCompleted(id: String, completed: Boolean) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        if (task.completed == completed) return
        val now = ZakDates.now()
        if (completed) {
            val done = task.copy(completed = true, completedAt = now, updatedAt = now)
            saveTask(done)
            if (task.recurrence != Recurrence.NONE) {
                RecurrenceEngine.spawnNext(task, now)?.let { next ->
                    saveTask(next.copy(sortOrder = nextTaskSortOrder(next.projectId)))
                }
            }
        } else {
            saveTask(task.copy(completed = false, completedAt = null, updatedAt = now))
        }
        rescheduleReminders()
    }

    fun toggleCompleted(id: String) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        setCompleted(id, !task.completed)
    }

    fun deleteTask(id: String) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        val now = ZakDates.now()
        saveTask(task.copy(deletedAt = now, updatedAt = now))
        rescheduleReminders()
    }

    fun restoreTask(id: String) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        val now = ZakDates.now()
        saveTask(task.copy(deletedAt = null, updatedAt = now))
        rescheduleReminders()
    }

    /** 永久删除（回收站清空）：本地删除并记录待同步清除 id，下次同步时服务端同步移除。 */
    fun purgeTask(id: String) {
        tasks.removeAll { it.id == id }
        db.delete(LocalDatabase.TASKS, id)
        dirtyTasks -= id
        purgedTasks += id
        persistPurged()
        rescheduleReminders()
    }

    fun restoreAllTrash() {
        val now = ZakDates.now()
        tasks.filter { it.deletedAt != null }.forEach { saveTask(it.copy(deletedAt = null, updatedAt = now)) }
        rescheduleReminders()
    }

    fun emptyTrash() {
        tasks.filter { it.deletedAt != null }.map { it.id }.forEach { purgeTask(it) }
    }

    fun setArchived(id: String, archived: Boolean) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        val now = ZakDates.now()
        saveTask(task.copy(archived = archived, updatedAt = now))
        rescheduleReminders()
    }

    fun bulkComplete(ids: Collection<String>, completed: Boolean) {
        ids.toList().forEach { setCompleted(it, completed) }
    }

    fun bulkDelete(ids: Collection<String>) {
        val now = ZakDates.now()
        ids.toList().forEach { id ->
            tasks.firstOrNull { it.id == id }?.let { saveTask(it.copy(deletedAt = now, updatedAt = now)) }
        }
        rescheduleReminders()
    }

    fun bulkArchive(ids: Collection<String>, archived: Boolean) {
        val now = ZakDates.now()
        ids.toList().forEach { id ->
            tasks.firstOrNull { it.id == id }?.let { saveTask(it.copy(archived = archived, updatedAt = now)) }
        }
    }

    fun bulkMove(ids: Collection<String>, projectId: String?) {
        val now = ZakDates.now()
        ids.toList().forEach { id ->
            tasks.firstOrNull { it.id == id }?.let { saveTask(it.copy(projectId = projectId, updatedAt = now)) }
        }
    }

    fun bulkTag(ids: Collection<String>, tagId: String, add: Boolean) {
        val now = ZakDates.now()
        ids.toList().forEach { id ->
            tasks.firstOrNull { it.id == id }?.let { t ->
                val newTags = if (add) (t.tags + tagId).distinct() else t.tags - tagId
                saveTask(t.copy(tags = newTags, updatedAt = now))
            }
        }
    }

    /** 手动拖拽排序：按给定顺序写入 sortOrder。 */
    fun reorderTasks(orderedIds: List<String>) {
        val now = ZakDates.now()
        orderedIds.forEachIndexed { index, id ->
            tasks.firstOrNull { it.id == id }?.let { t ->
                val order = index.toDouble()
                if (t.sortOrder != order) saveTask(t.copy(sortOrder = order, updatedAt = now))
            }
        }
    }

    fun addSubtask(taskId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val task = tasks.firstOrNull { it.id == taskId } ?: return
        updateTask(task.copy(subtasks = task.subtasks + Subtask(ZakDates.newId(), trimmed)))
    }

    fun toggleSubtask(taskId: String, subtaskId: String) {
        val task = tasks.firstOrNull { it.id == taskId } ?: return
        updateTask(task.copy(subtasks = task.subtasks.map { if (it.id == subtaskId) it.copy(done = !it.done) else it }))
    }

    fun deleteSubtask(taskId: String, subtaskId: String) {
        val task = tasks.firstOrNull { it.id == taskId } ?: return
        updateTask(task.copy(subtasks = task.subtasks.filterNot { it.id == subtaskId }))
    }

    // ───────────────────────── 项目 CRUD ─────────────────────────

    fun createProject(name: String, colorArgb: Long, icon: String): Project {
        val now = ZakDates.now()
        val p = Project(
            id = ZakDates.newId(),
            name = name.trim().ifBlank { "未命名项目" },
            colorArgb = colorArgb,
            icon = icon,
            sortOrder = nextProjectSortOrder(),
            createdAt = now,
            updatedAt = now,
        )
        saveProject(p)
        return p
    }

    fun updateProject(project: Project): Project {
        val p = project.copy(updatedAt = ZakDates.now())
        saveProject(p)
        return p
    }

    fun deleteProject(id: String) {
        val project = projects.firstOrNull { it.id == id } ?: return
        val now = ZakDates.now()
        tasks.filter { it.projectId == id && it.deletedAt == null }.forEach { t ->
            saveTask(t.copy(projectId = null, updatedAt = now))
        }
        saveProject(project.copy(deletedAt = now, updatedAt = now))
    }

    // ───────────────────────── 标签 CRUD ─────────────────────────

    fun createTag(name: String, colorArgb: Long): Tag {
        val trimmed = name.trim().ifBlank { "标签" }
        val existing = tags.firstOrNull { it.deletedAt == null && it.name.equals(trimmed, ignoreCase = true) }
        if (existing != null) return existing
        val now = ZakDates.now()
        val tag = Tag(id = ZakDates.newId(), name = trimmed, colorArgb = colorArgb, createdAt = now, updatedAt = now)
        saveTag(tag)
        return tag
    }

    fun updateTag(tag: Tag): Tag {
        val t = tag.copy(updatedAt = ZakDates.now())
        saveTag(t)
        return t
    }

    fun deleteTag(id: String) {
        val tag = tags.firstOrNull { it.id == id } ?: return
        val now = ZakDates.now()
        tasks.filter { id in it.tags }.forEach { t ->
            saveTask(t.copy(tags = t.tags - id, updatedAt = now))
        }
        saveTag(tag.copy(deletedAt = now, updatedAt = now))
    }

    // ───────────────────────── 设置 ─────────────────────────

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(settings).let { if (it.serverUrl.isBlank()) it.copy(serverUrl = platform.defaultServerUrl) else it }
        if (updated == settings) return
        val notificationsChanged = updated.notificationsEnabled != settings.notificationsEnabled
        settings = updated
        persistSettings()
        if (notificationsChanged) rescheduleReminders()
    }

    fun markGuideSeen() = updateSettings { it.copy(guideSeen = true) }
    fun resetGuide() = updateSettings { it.copy(guideSeen = false) }

    // ───────────────────────── 账号与同步 ─────────────────────────

    private fun normalizeBase(url: String): String {
        var u = url.trim().trimEnd('/')
        if (u.isEmpty()) u = platform.defaultServerUrl
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "http://$u"
        return u
    }

    private fun errorMessage(code: Int, body: String): String {
        val parsed = runCatching { json.decodeFromString<AuthResponse>(body) }.getOrNull()
        if (!parsed?.error.isNullOrBlank()) return parsed!!.error!!
        val generic = runCatching { json.decodeFromString<Map<String, String>>(body) }.getOrNull()
        val msg = generic?.get("error") ?: generic?.get("message")
        if (!msg.isNullOrBlank()) return msg
        return when (code) {
            401 -> "认证失败，请重新登录"
            404 -> "服务端接口不存在（请确认服务端版本）"
            in 500..599 -> "服务端错误（$code）"
            else -> "请求失败（$code）"
        }
    }

    suspend fun register(baseUrl: String, username: String, password: String): Result<Unit> = authCall("/api/auth/register", baseUrl, username, password)
    suspend fun login(baseUrl: String, username: String, password: String): Result<Unit> = authCall("/api/auth/login", baseUrl, username, password)

    private suspend fun authCall(path: String, baseUrl: String, username: String, password: String): Result<Unit> {
        val u = username.trim()
        if (u.length < 3) return Result.failure(Exception("用户名至少 3 个字符"))
        if (password.length < 6) return Result.failure(Exception("密码至少 6 个字符"))
        val base = normalizeBase(baseUrl)
        val res = HttpClient.request(
            method = "POST",
            url = "$base$path",
            body = json.encodeToString(AuthRequest(u, password)),
        )
        if (res.error != null) return Result.failure(Exception("无法连接服务器：${res.error}"))
        val parsed = runCatching { json.decodeFromString<AuthResponse>(res.body) }.getOrNull()
        if (!res.ok || parsed?.token.isNullOrBlank()) {
            return Result.failure(Exception(errorMessage(res.code, res.body)))
        }
        updateSettings {
            it.copy(
                serverUrl = base,
                token = parsed!!.token!!,
                username = parsed.user?.username ?: u,
                userId = parsed.user?.id ?: 0,
                lastSyncAt = 0,
            )
        }
        return Result.success(Unit)
    }

    fun logout() {
        updateSettings { it.copy(token = "", username = "", userId = 0, lastSyncAt = 0) }
        syncStatus = SyncStatus.IDLE
        syncMessage = null
        lastSyncError = null
    }

    /**
     * 双向同步：上传 dirty 记录 + 本地永久删除的 id；服务端按 updatedAt LWW 合并并返回完整数据集；
     * 客户端以服务端数据集回填（保留同步期间新产生的本地 dirty 修改）。
     */
    suspend fun syncNow(): Result<String> {
        if (settings.token.isBlank()) return Result.failure(Exception("请先登录账号"))
        if (syncStatus == SyncStatus.SYNCING) return Result.failure(Exception("正在同步中"))
        syncStatus = SyncStatus.SYNCING
        lastSyncError = null
        syncMessage = null
        val base = normalizeBase(settings.serverUrl)
        val pushedTasks = tasks.filter { it.id in dirtyTasks }.toList()
        val pushedProjects = projects.filter { it.id in dirtyProjects }.toList()
        val pushedTags = tags.filter { it.id in dirtyTags }.toList()
        val request = SyncRequest(
            since = settings.lastSyncAt,
            changes = ChangeSet(tasks = pushedTasks, projects = pushedProjects, tags = pushedTags),
            purgedTaskIds = purgedTasks.toList(),
            purgedProjectIds = purgedProjects.toList(),
            purgedTagIds = purgedTags.toList(),
        )
        val res = HttpClient.request(
            method = "POST",
            url = "$base/api/v2/sync",
            headers = mapOf("Authorization" to "Bearer ${settings.token}"),
            body = json.encodeToString(request),
            timeoutMs = 20_000,
        )
        if (res.error != null) {
            syncStatus = SyncStatus.ERROR
            lastSyncError = "无法连接服务器：${res.error}"
            return Result.failure(Exception(lastSyncError))
        }
        if (!res.ok) {
            val msg = errorMessage(res.code, res.body)
            syncStatus = SyncStatus.ERROR
            lastSyncError = msg
            return Result.failure(Exception(msg))
        }
        val parsed = runCatching { json.decodeFromString<SyncResponse>(res.body) }.getOrNull()
        if (parsed == null || parsed.error != null) {
            val msg = parsed?.error ?: "同步响应解析失败"
            syncStatus = SyncStatus.ERROR
            lastSyncError = msg
            return Result.failure(Exception(msg))
        }
        withContext(Dispatchers.Main.immediate) {
            applySync(parsed, pushedTasks.map { it.id }.toSet(), pushedProjects.map { it.id }.toSet(), pushedTags.map { it.id }.toSet())
        }
        val now = ZakDates.now()
        val serverTime = if (parsed.serverTime > 0) parsed.serverTime else now
        updateSettings { it.copy(lastSyncAt = serverTime) }
        syncStatus = SyncStatus.SUCCESS
        val total = parsed.tasks.size + parsed.projects.size + parsed.tags.size
        val msg = "同步完成 · 云端共 ${parsed.tasks.size} 条任务"
        syncMessage = msg
        return Result.success(msg)
    }

    private fun applySync(
        parsed: SyncResponse,
        pushedTaskIds: Set<String>,
        pushedProjectIds: Set<String>,
        pushedTagIds: Set<String>,
    ) {
        // 任务
        val serverTaskIds = parsed.tasks.map { it.id }.toSet()
        val keepDirtyTasks = tasks.filter { it.id in dirtyTasks && it.id !in pushedTaskIds && it.id !in serverTaskIds }
        tasks.clear(); tasks.addAll(parsed.tasks); tasks.addAll(keepDirtyTasks)
        db.clear(LocalDatabase.TASKS)
        db.putAll(LocalDatabase.TASKS, parsed.tasks.map { StoredRow(it.id, json.encodeToString(it), false) })
        dirtyTasks.clear()
        keepDirtyTasks.forEach { dirtyTasks += it.id; db.put(LocalDatabase.TASKS, it.id, json.encodeToString(it), true) }

        // 项目
        val serverProjectIds = parsed.projects.map { it.id }.toSet()
        val keepDirtyProjects = projects.filter { it.id in dirtyProjects && it.id !in pushedProjectIds && it.id !in serverProjectIds }
        projects.clear(); projects.addAll(parsed.projects); projects.addAll(keepDirtyProjects)
        db.clear(LocalDatabase.PROJECTS)
        db.putAll(LocalDatabase.PROJECTS, parsed.projects.map { StoredRow(it.id, json.encodeToString(it), false) })
        dirtyProjects.clear()
        keepDirtyProjects.forEach { dirtyProjects += it.id; db.put(LocalDatabase.PROJECTS, it.id, json.encodeToString(it), true) }

        // 标签
        val serverTagIds = parsed.tags.map { it.id }.toSet()
        val keepDirtyTags = tags.filter { it.id in dirtyTags && it.id !in pushedTagIds && it.id !in serverTagIds }
        tags.clear(); tags.addAll(parsed.tags); tags.addAll(keepDirtyTags)
        db.clear(LocalDatabase.TAGS)
        db.putAll(LocalDatabase.TAGS, parsed.tags.map { StoredRow(it.id, json.encodeToString(it), false) })
        dirtyTags.clear()
        keepDirtyTags.forEach { dirtyTags += it.id; db.put(LocalDatabase.TAGS, it.id, json.encodeToString(it), true) }

        purgedTasks.clear(); purgedProjects.clear(); purgedTags.clear()
        persistPurged()
        rescheduleReminders()
    }

    // ───────────────────────── 数据导出 / 导入 ─────────────────────────

    fun buildBackupJson(now: Long = ZakDates.now()): String {
        val backup = BackupFile(version = 1, exportedAt = now, tasks = tasks.toList(), projects = projects.toList(), tags = tags.toList())
        return json.encodeToString(backup)
    }

    fun exportBackup(): String {
        val now = ZakDates.now()
        val content = buildBackupJson(now)
        val parts = ZakDates.dateParts(now)
        val clock = ZakDates.clockText(now).replace(":", "")
        val name = "zaktodo-backup-%04d%02d%02d-%s.json".format(parts.first, parts.second, parts.third, clock)
        return platform.exportJson(name, content)
    }

    /** 导入备份：替换本地数据并全部标记 dirty，下次同步覆盖云端。 */
    fun importBackup(text: String): Result<String> {
        val backup = runCatching { json.decodeFromString<BackupFile>(text.trim()) }.getOrNull()
            ?: return Result.failure(Exception("备份文件格式不正确"))
        if (backup.version > 1) return Result.failure(Exception("备份版本过新（v${backup.version}），请升级应用"))
        val now = ZakDates.now()
        val newTags = backup.tags.map { it.copy(id = it.id.ifBlank { ZakDates.newId() }, updatedAt = now) }
        val newProjects = backup.projects.map { it.copy(id = it.id.ifBlank { ZakDates.newId() }, updatedAt = now) }
        val tagIds = newTags.map { it.id }.toSet()
        val projectIds = newProjects.map { it.id }.toSet()
        val newTasks = backup.tasks.map {
            it.copy(
                id = it.id.ifBlank { ZakDates.newId() },
                projectId = it.projectId?.takeIf { pid -> pid in projectIds },
                tags = it.tags.filter { tid -> tid in tagIds },
                updatedAt = now,
            )
        }
        tags.clear(); tags.addAll(newTags)
        projects.clear(); projects.addAll(newProjects)
        tasks.clear(); tasks.addAll(newTasks)
        db.clear(LocalDatabase.TAGS); db.clear(LocalDatabase.PROJECTS); db.clear(LocalDatabase.TASKS)
        dirtyTags.clear(); dirtyProjects.clear(); dirtyTasks.clear()
        db.putAll(LocalDatabase.TAGS, newTags.map { StoredRow(it.id, json.encodeToString(it), true) })
        db.putAll(LocalDatabase.PROJECTS, newProjects.map { StoredRow(it.id, json.encodeToString(it), true) })
        db.putAll(LocalDatabase.TASKS, newTasks.map { StoredRow(it.id, json.encodeToString(it), true) })
        dirtyTags += newTags.map { it.id }
        dirtyProjects += newProjects.map { it.id }
        dirtyTasks += newTasks.map { it.id }
        rescheduleReminders()
        return Result.success("已导入 ${newTasks.size} 条任务、${newProjects.size} 个项目、${newTags.size} 个标签")
    }

    fun wipeLocalData() {
        tasks.clear(); projects.clear(); tags.clear()
        LocalDatabase.TABLES.forEach { db.clear(it) }
        dirtyTasks.clear(); dirtyProjects.clear(); dirtyTags.clear()
        rescheduleReminders()
    }

    companion object {
        private const val KEY_SETTINGS = "settings"
        private const val KEY_PURGED = "purged"
    }
}
