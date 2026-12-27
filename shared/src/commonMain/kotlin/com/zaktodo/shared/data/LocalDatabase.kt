package com.zaktodo.shared.data

/** 本地 SQLite 中的一行：id + JSON payload + 是否有待同步修改。 */
data class StoredRow(val id: String, val payload: String, val dirty: Boolean)

/**
 * 本地缓存接口（Android：SQLiteOpenHelper；Desktop：sqlite-jdbc）。
 * 表：tasks / projects / tags 存 JSON 行与 dirty 标志；kv 存设置等键值。
 */
interface LocalDatabase {
    fun loadAll(table: String): List<StoredRow>
    fun put(table: String, id: String, payload: String, dirty: Boolean)
    fun putAll(table: String, rows: List<StoredRow>)
    fun delete(table: String, id: String)
    fun clear(table: String)
    fun kvGet(key: String): String?
    fun kvPut(key: String, value: String)
    fun kvRemove(key: String)

    companion object {
        const val TASKS = "tasks"
        const val PROJECTS = "projects"
        const val TAGS = "tags"
        val TABLES = listOf(TASKS, PROJECTS, TAGS)
    }
}
