package pl.kociswiat.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Cat(val id: Long, val name: String, val breed: String, val birth: String, val notes: String, val weight: String)

class CatDatabase(context: Context) : SQLiteOpenHelper(context, "koci_swiat.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE cats(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, breed TEXT, birth TEXT, notes TEXT, weight TEXT)")
        db.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, kind TEXT NOT NULL, value TEXT NOT NULL, created_at TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun cats(): List<Cat> {
        val result = mutableListOf<Cat>()
        readableDatabase.rawQuery("SELECT id,name,breed,birth,notes,weight FROM cats ORDER BY name", null).use { c ->
            while (c.moveToNext()) result += Cat(c.getLong(0), c.getString(1), c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "", c.getString(5) ?: "")
        }
        return result
    }
    fun addCat(name: String, breed: String, birth: String, notes: String) {
        val v = ContentValues().apply { put("name", name); put("breed", breed); put("birth", birth); put("notes", notes); put("weight", "") }
        writableDatabase.insert("cats", null, v)
    }
    fun addEntry(catId: Long, kind: String, value: String) {
        val v = ContentValues().apply {
            put("cat_id", catId); put("kind", kind); put("value", value)
            put("created_at", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date()))
        }
        writableDatabase.insert("entries", null, v)
        if (kind == "Waga") writableDatabase.execSQL("UPDATE cats SET weight=? WHERE id=?", arrayOf(value, catId))
    }
    fun history(catId: Long): List<String> {
        val rows = mutableListOf<String>()
        readableDatabase.rawQuery("SELECT kind,value,created_at FROM entries WHERE cat_id=? ORDER BY id DESC", arrayOf(catId.toString())).use { c ->
            while (c.moveToNext()) rows += "${c.getString(0)}: ${c.getString(1)} — ${c.getString(2)}"
        }
        return rows
    }
}
