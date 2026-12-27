package com.zaktodo.shared.data

import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet

/** Desktop 本地 SQLite 缓存（sqlite-jdbc）。默认位置 ~/Library/Application Support/ZakTodo/zaktodo.db（macOS）。 */
class DesktopLocalDatabase(private val path: String) : LocalDatabase {
    private val conn: Connection = open()

    private fun open(): Connection {
        val file = File(path)
        file.parentFile?.mkdirs()
        Class.forName("org.sqlite.JDBC")
        val c = DriverManager.getConnection("jdbc:sqlite:${file.absolutePath}")
        c.createStatement().use { st ->
            st.execute("PRAGMA journal_mode=WAL")
            LocalDatabase.TABLES.forEach { table ->
                st.execute("CREATE TABLE IF NOT EXISTS $table (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL, dirty INTEGER NOT NULL DEFAULT 0)")
            }
            st.execute("CREATE TABLE IF NOT EXISTS kv (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)")
        }
        return c
    }

    @Synchronized
    override fun loadAll(table: String): List<StoredRow> {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        val out = ArrayList<StoredRow>()
        conn.prepareStatement("SELECT id, payload, dirty FROM $table").use { ps ->
            ps.executeQuery().use { rs: ResultSet ->
                while (rs.next()) out += StoredRow(rs.getString(1), rs.getString(2), rs.getInt(3) != 0)
            }
        }
        return out
    }

    @Synchronized
    override fun put(table: String, id: String, payload: String, dirty: Boolean) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        conn.prepareStatement("INSERT INTO $table (id, payload, dirty) VALUES (?, ?, ?) ON CONFLICT(id) DO UPDATE SET payload = excluded.payload, dirty = excluded.dirty").use { ps ->
            ps.setString(1, id); ps.setString(2, payload); ps.setInt(3, if (dirty) 1 else 0)
            ps.executeUpdate()
        }
    }

    @Synchronized
    override fun putAll(table: String, rows: List<StoredRow>) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        val prev = conn.autoCommit
        conn.autoCommit = false
        try {
            conn.prepareStatement("INSERT INTO $table (id, payload, dirty) VALUES (?, ?, ?) ON CONFLICT(id) DO UPDATE SET payload = excluded.payload, dirty = excluded.dirty").use { ps ->
                rows.forEach { row ->
                    ps.setString(1, row.id); ps.setString(2, row.payload); ps.setInt(3, if (row.dirty) 1 else 0)
                    ps.addBatch()
                }
                ps.executeBatch()
            }
            conn.commit()
        } catch (t: Throwable) {
            conn.rollback()
            throw t
        } finally {
            conn.autoCommit = prev
        }
    }

    @Synchronized
    override fun delete(table: String, id: String) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        conn.prepareStatement("DELETE FROM $table WHERE id = ?").use { ps: PreparedStatement ->
            ps.setString(1, id); ps.executeUpdate()
        }
    }

    @Synchronized
    override fun clear(table: String) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        conn.createStatement().use { it.executeUpdate("DELETE FROM $table") }
    }

    @Synchronized
    override fun kvGet(key: String): String? {
        conn.prepareStatement("SELECT payload FROM kv WHERE id = ?").use { ps ->
            ps.setString(1, key)
            ps.executeQuery().use { rs -> return if (rs.next()) rs.getString(1) else null }
        }
    }

    @Synchronized
    override fun kvPut(key: String, value: String) {
        conn.prepareStatement("INSERT INTO kv (id, payload) VALUES (?, ?) ON CONFLICT(id) DO UPDATE SET payload = excluded.payload").use { ps ->
            ps.setString(1, key); ps.setString(2, value); ps.executeUpdate()
        }
    }

    @Synchronized
    override fun kvRemove(key: String) {
        conn.prepareStatement("DELETE FROM kv WHERE id = ?").use { ps ->
            ps.setString(1, key); ps.executeUpdate()
        }
    }

    @Synchronized
    fun close() {
        runCatching { conn.close() }
    }

    companion object {
        fun defaultPath(): String {
            System.getProperty("zaktodo.db.path")?.takeIf { it.isNotBlank() }?.let { return it }
            val home = System.getProperty("user.home")
            val os = System.getProperty("os.name").lowercase()
            return when {
                os.contains("mac") -> "$home/Library/Application Support/ZakTodo/zaktodo.db"
                os.contains("win") -> "$home/ZakTodo/zaktodo.db"
                else -> "$home/.zaktodo/zaktodo.db"
            }
        }
    }
}
