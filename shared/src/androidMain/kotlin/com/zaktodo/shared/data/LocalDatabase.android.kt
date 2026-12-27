package com.zaktodo.shared.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Android 本地 SQLite 缓存（SQLiteOpenHelper）。 */
class AndroidLocalDatabase(context: Context) : LocalDatabase {
    private val helper = Helper(context.applicationContext)

    @Synchronized
    override fun loadAll(table: String): List<StoredRow> {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        val out = ArrayList<StoredRow>()
        helper.readableDatabase.rawQuery("SELECT id, payload, dirty FROM $table", null).use { c ->
            while (c.moveToNext()) {
                out += StoredRow(c.getString(0), c.getString(1), c.getInt(2) != 0)
            }
        }
        return out
    }

    @Synchronized
    override fun put(table: String, id: String, payload: String, dirty: Boolean) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        val values = ContentValues().apply {
            put("id", id)
            put("payload", payload)
            put("dirty", if (dirty) 1 else 0)
        }
        helper.writableDatabase.insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    override fun putAll(table: String, rows: List<StoredRow>) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            rows.forEach { row ->
                val values = ContentValues().apply {
                    put("id", row.id)
                    put("payload", row.payload)
                    put("dirty", if (row.dirty) 1 else 0)
                }
                db.insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    override fun delete(table: String, id: String) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        helper.writableDatabase.delete(table, "id = ?", arrayOf(id))
    }

    @Synchronized
    override fun clear(table: String) {
        require(table in LocalDatabase.TABLES) { "unknown table: $table" }
        helper.writableDatabase.delete(table, null, null)
    }

    @Synchronized
    override fun kvGet(key: String): String? {
        helper.readableDatabase.rawQuery("SELECT payload FROM kv WHERE id = ?", arrayOf(key)).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    @Synchronized
    override fun kvPut(key: String, value: String) {
        val values = ContentValues().apply {
            put("id", key)
            put("payload", value)
        }
        helper.writableDatabase.insertWithOnConflict("kv", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    @Synchronized
    override fun kvRemove(key: String) {
        helper.writableDatabase.delete("kv", "id = ?", arrayOf(key))
    }

    private class Helper(context: Context) : SQLiteOpenHelper(context, NAME, null, VERSION) {
        override fun onCreate(db: SQLiteDatabase) {
            LocalDatabase.TABLES.forEach { table ->
                db.execSQL("CREATE TABLE IF NOT EXISTS $table (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL, dirty INTEGER NOT NULL DEFAULT 0)")
            }
            db.execSQL("CREATE TABLE IF NOT EXISTS kv (id TEXT PRIMARY KEY NOT NULL, payload TEXT NOT NULL)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

        companion object {
            const val NAME = "zaktodo.db"
            const val VERSION = 1
        }
    }
}
