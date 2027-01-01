package pl.kociswiat.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class Cat(val id: Long, val name: String, val breed: String, val birth: String, val notes: String, val weight: String, val photoPath: String = "", val gender: String = "", val litterDate: String = "", val litterCount: Int = 0, val litterNotes: String = "")

data class WeightMeasurement(val date: String, val value: Float)

data class CatReminder(val id: Long, val catId: Long, val catName: String, val kind: String, val title: String, val date: String, val time: String, val leadMinutes: Int)
data class HealthRecord(val id: Long, val catId: Long, val kind: String, val date: String, val details: String, val photoPath: String)
data class PregnancyRecord(val id: Long, val catId: Long, val catName: String, val matingDate: String, val dueDate: String)

class CatDatabase(private val appContext: Context) : SQLiteOpenHelper(appContext, "koci_swiat.db", null, 7) {
    fun loadTheme(): String = appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE)
        .getString("theme", "Ciemny") ?: "Ciemny"

    fun loadFontScale(): Float = appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE)
        .getFloat("font_scale", 1f)

    fun saveFontScale(scale: Float) {
        appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE)
            .edit().putFloat("font_scale", scale).apply()
    }

    fun saveTheme(theme: String) {
        appContext.getSharedPreferences("koci_swiat_settings", Context.MODE_PRIVATE)
            .edit().putString("theme", theme).apply()
    }
    fun keepPhotoPermission(uri: android.net.Uri) {
        appContext.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    /** Copies selected and camera-created images into app-private storage. */
    fun copyPhotoToPrivateStorage(uri: Uri): String {
        val directory = File(appContext.filesDir, "cat_photos").apply { mkdirs() }
        val mime = appContext.contentResolver.getType(uri).orEmpty().lowercase()
        val extension = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            else -> "jpg"
        }
        val target = File(directory, "photo_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}.$extension")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Nie można odczytać wybranego zdjęcia.")
        return Uri.fromFile(target).toString()
    }

    /** Migrates gallery references saved by older versions into private storage. */
    fun migrateLegacyPhotosToPrivateStorage() {
        readableDatabase.rawQuery("SELECT id,photo_path FROM cats WHERE photo_path LIKE 'content:%'", null).use { cursor ->
            val rows = mutableListOf<Pair<Long, String>>()
            while (cursor.moveToNext()) rows += cursor.getLong(0) to cursor.getString(1)
            rows.forEach { (id, path) -> runCatching { updateCatPhoto(id, copyPhotoToPrivateStorage(Uri.parse(path))) } }
        }
        readableDatabase.rawQuery("SELECT id,photo_path FROM health_records WHERE photo_path LIKE 'content:%'", null).use { cursor ->
            val rows = mutableListOf<Pair<Long, String>>()
            while (cursor.moveToNext()) rows += cursor.getLong(0) to cursor.getString(1)
            rows.forEach { (id, path) -> runCatching { updateHealthRecordPhoto(id, copyPhotoToPrivateStorage(Uri.parse(path))) } }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE cats(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, breed TEXT, birth TEXT, notes TEXT, weight TEXT, photo_path TEXT NOT NULL DEFAULT '', gender TEXT NOT NULL DEFAULT 'niepodano', litter_date TEXT NOT NULL DEFAULT '', litter_count INTEGER NOT NULL DEFAULT 0, litter_notes TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, kind TEXT NOT NULL, value TEXT NOT NULL, created_at TEXT NOT NULL)")
        db.execSQL("CREATE INDEX entries_cat_id_idx ON entries(cat_id)")
        db.execSQL("CREATE TABLE reminders(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, kind TEXT NOT NULL, title TEXT NOT NULL, date TEXT NOT NULL, time TEXT NOT NULL, lead_minutes INTEGER NOT NULL DEFAULT 1440, notified INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE health_records(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, kind TEXT NOT NULL, date TEXT NOT NULL, details TEXT NOT NULL, photo_path TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE pregnancies(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, mating_date TEXT NOT NULL, due_date TEXT NOT NULL)")
        db.execSQL("CREATE INDEX pregnancies_cat_id_idx ON pregnancies(cat_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE cats ADD COLUMN photo_path TEXT NOT NULL DEFAULT ''")
            db.execSQL("CREATE INDEX IF NOT EXISTS entries_cat_id_idx ON entries(cat_id)")
        }
        if (oldVersion < 3) {
            db.execSQL("CREATE TABLE reminders(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, kind TEXT NOT NULL, title TEXT NOT NULL, date TEXT NOT NULL, time TEXT NOT NULL, lead_minutes INTEGER NOT NULL DEFAULT 1440, notified INTEGER NOT NULL DEFAULT 0)")
        }
        if (oldVersion < 4) db.execSQL("ALTER TABLE cats ADD COLUMN gender TEXT NOT NULL DEFAULT 'niepodano'")
        if (oldVersion < 5) db.execSQL("CREATE TABLE health_records(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, kind TEXT NOT NULL, date TEXT NOT NULL, details TEXT NOT NULL, photo_path TEXT NOT NULL DEFAULT '')")
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE cats ADD COLUMN litter_date TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cats ADD COLUMN litter_count INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE cats ADD COLUMN litter_notes TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 7) {
            db.execSQL("CREATE TABLE pregnancies(id INTEGER PRIMARY KEY AUTOINCREMENT, cat_id INTEGER NOT NULL, mating_date TEXT NOT NULL, due_date TEXT NOT NULL)")
            db.execSQL("CREATE INDEX pregnancies_cat_id_idx ON pregnancies(cat_id)")
        }
    }

    fun addPregnancy(catId: Long, matingDate: String, dueDate: String): Long {
        val values = ContentValues().apply { put("cat_id", catId); put("mating_date", matingDate); put("due_date", dueDate) }
        return writableDatabase.insert("pregnancies", null, values)
    }

    fun pregnancies(): List<PregnancyRecord> {
        val rows = mutableListOf<PregnancyRecord>()
        readableDatabase.rawQuery("SELECT p.id,p.cat_id,c.name,p.mating_date,p.due_date FROM pregnancies p JOIN cats c ON c.id=p.cat_id ORDER BY p.due_date,p.id", null).use { cursor ->
            while (cursor.moveToNext()) rows += PregnancyRecord(cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3), cursor.getString(4))
        }
        return rows
    }

    fun deletePregnancy(id: Long) { writableDatabase.delete("pregnancies", "id=?", arrayOf(id.toString())) }

    fun addReminder(catId: Long, kind: String, title: String, date: String, time: String, leadMinutes: Int): Long {
        val v = ContentValues().apply {
            put("cat_id", catId); put("kind", kind); put("title", title)
            put("date", date); put("time", time); put("lead_minutes", leadMinutes); put("notified", 0)
        }
        return writableDatabase.insert("reminders", null, v)
    }

    fun reminders(): List<CatReminder> {
        val rows = mutableListOf<CatReminder>()
        readableDatabase.rawQuery("SELECT r.id,r.cat_id,c.name,r.kind,r.title,r.date,r.time,r.lead_minutes FROM reminders r JOIN cats c ON c.id=r.cat_id ORDER BY r.date,r.time", null).use { c ->
            while (c.moveToNext()) rows += CatReminder(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6), c.getInt(7))
        }
        return rows
    }

    fun updateReminder(id: Long, kind: String, title: String, date: String, time: String, leadMinutes: Int) {
        val values = ContentValues().apply {
            put("kind", kind); put("title", title); put("date", date); put("time", time)
            put("lead_minutes", leadMinutes); put("notified", 0)
        }
        writableDatabase.update("reminders", values, "id=?", arrayOf(id.toString()))
    }

    fun exportBackup(uri: Uri) {
        writableDatabase.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { }
        close()
        val databaseFile = appContext.getDatabasePath("koci_swiat.db")
        appContext.contentResolver.openOutputStream(uri)?.use { output ->
            ZipOutputStream(output).use { zip ->
                if (!databaseFile.exists()) throw IllegalStateException("Brak bazy danych.")
                zip.putNextEntry(ZipEntry("koci_swiat.db"))
                FileInputStream(databaseFile).use { it.copyTo(zip) }
                zip.closeEntry()
                listOf("cat_photos", "imported_cat_photos").forEach { folderName ->
                    val folder = File(appContext.filesDir, folderName)
                    folder.listFiles()?.filter { it.isFile }?.forEach { photo ->
                        zip.putNextEntry(ZipEntry("photos/$folderName/${photo.name}"))
                        FileInputStream(photo).use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        } ?: throw IllegalStateException("Nie można zapisać kopii.")
    }

    fun restoreBackup(uri: Uri) {
        close()
        val databaseFile = appContext.getDatabasePath("koci_swiat.db")
        val temporaryFile = File(appContext.cacheDir, "restore_koci_swiat.db")
        var found = false
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.name == "koci_swiat.db" -> {
                            FileOutputStream(temporaryFile).use { zip.copyTo(it) }
                            found = true
                        }
                        entry.name.startsWith("photos/") && !entry.isDirectory -> {
                            val parts = entry.name.split("/")
                            if (parts.size == 3 && parts[1] in listOf("cat_photos", "imported_cat_photos") &&
                                parts[2].matches(Regex("[A-Za-z0-9_.-]+"))) {
                                val folder = File(appContext.filesDir, parts[1]).apply { mkdirs() }
                                val target = File(folder, parts[2])
                                FileOutputStream(target).use { zip.copyTo(it) }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } ?: throw IllegalStateException("Nie można odczytać kopii.")
        if (!found) throw IllegalArgumentException("To nie jest kopia Kociego Świata.")
        val check = SQLiteDatabase.openDatabase(temporaryFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            check.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='cats'", null).use {
                if (!it.moveToFirst()) throw IllegalArgumentException("Baza kopii jest nieprawidłowa.")
            }
        } finally { check.close() }
        databaseFile.parentFile?.mkdirs()
        File(databaseFile.path + "-wal").delete()
        File(databaseFile.path + "-shm").delete()
        if (!temporaryFile.renameTo(databaseFile)) {
            temporaryFile.copyTo(databaseFile, overwrite = true)
            temporaryFile.delete()
        }
        // Repoint photo URIs to this installation's private files after restoring on another device.
        val restoredDb = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            fun repoint(table: String, idColumn: String) {
                restoredDb.rawQuery("SELECT $idColumn,photo_path FROM $table", null).use { cursor ->
                    val updates = mutableListOf<Pair<Long, String>>()
                    while (cursor.moveToNext()) {
                        val oldPath = cursor.getString(1).orEmpty()
                        val fileName = Uri.parse(oldPath).lastPathSegment ?: File(oldPath).name
                        if (fileName.isNotBlank()) {
                            val candidate = listOf("cat_photos", "imported_cat_photos")
                                .map { File(File(appContext.filesDir, it), fileName) }.firstOrNull { it.isFile }
                            if (candidate != null) updates += cursor.getLong(0) to Uri.fromFile(candidate).toString()
                        }
                    }
                    updates.forEach { (id, newPath) ->
                        restoredDb.execSQL("UPDATE $table SET photo_path=? WHERE $idColumn=?", arrayOf(newPath, id))
                    }
                }
            }
            repoint("cats", "id")
            repoint("health_records", "id")
        } finally { restoredDb.close() }
    }

    fun deleteReminder(id: Long) {
        writableDatabase.delete("reminders", "id=?", arrayOf(id.toString()))
    }

    fun cats(): List<Cat> {
        val result = mutableListOf<Cat>()
        readableDatabase.rawQuery("SELECT id,name,breed,birth,notes,weight,photo_path,gender,litter_date,litter_count,litter_notes FROM cats ORDER BY name", null).use { c ->
            while (c.moveToNext()) result += Cat(c.getLong(0), c.getString(1), c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "", c.getString(5) ?: "", c.getString(6) ?: "", c.getString(7) ?: "", c.getString(8) ?: "", c.getInt(9), c.getString(10) ?: "")
        }
        return result
    }

    fun addCat(name: String, breed: String, birth: String, notes: String, gender: String = "", litterDate: String = "", litterCount: Int = 0, litterNotes: String = "") {
        val v = ContentValues().apply { put("name", name); put("breed", breed); put("birth", birth); put("notes", notes); put("weight", ""); put("photo_path", ""); put("gender", gender); put("litter_date", if (gender == "Kotka") litterDate else ""); put("litter_count", if (gender == "Kotka") litterCount else 0); put("litter_notes", if (gender == "Kotka") litterNotes else "") }
        writableDatabase.insert("cats", null, v)
    }

    fun updateCat(catId: Long, name: String, breed: String, birth: String, notes: String, gender: String, litterDate: String = "", litterCount: Int = 0, litterNotes: String = "") {
        val values = ContentValues().apply { put("name", name); put("breed", breed); put("birth", birth); put("notes", notes); put("gender", gender); put("litter_date", if (gender == "Kotka") litterDate else ""); put("litter_count", if (gender == "Kotka") litterCount else 0); put("litter_notes", if (gender == "Kotka") litterNotes else "") }
        writableDatabase.update("cats", values, "id=?", arrayOf(catId.toString()))
    }

    fun deleteCat(catId: Long) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("entries", "cat_id=?", arrayOf(catId.toString()))
            writableDatabase.delete("reminders", "cat_id=?", arrayOf(catId.toString()))
            writableDatabase.delete("health_records", "cat_id=?", arrayOf(catId.toString()))
            writableDatabase.delete("pregnancies", "cat_id=?", arrayOf(catId.toString()))
            writableDatabase.delete("cats", "id=?", arrayOf(catId.toString()))
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }

    fun updateCatPhoto(catId: Long, photoPath: String) {
        val v = ContentValues().apply { put("photo_path", photoPath) }
        writableDatabase.update("cats", v, "id=?", arrayOf(catId.toString()))
    }


    fun addHealthRecord(catId: Long, kind: String, date: String, details: String, photoPath: String): Long {
        val values = ContentValues().apply { put("cat_id", catId); put("kind", kind); put("date", date); put("details", details); put("photo_path", photoPath) }
        return writableDatabase.insert("health_records", null, values)
    }

    fun deleteHealthRecord(recordId: Long) {
        writableDatabase.delete("health_records", "id=?", arrayOf(recordId.toString()))
    }

    fun updateHealthRecordPhoto(recordId: Long, photoPath: String) {
        val values = ContentValues().apply { put("photo_path", photoPath) }
        writableDatabase.update("health_records", values, "id=?", arrayOf(recordId.toString()))
    }

    fun healthRecords(catId: Long): List<HealthRecord> {
        val rows = mutableListOf<HealthRecord>()
        readableDatabase.rawQuery("SELECT id,cat_id,kind,date,details,photo_path FROM health_records WHERE cat_id=? ORDER BY date DESC,id DESC", arrayOf(catId.toString())).use { cursor ->
            while (cursor.moveToNext()) rows += HealthRecord(cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3), cursor.getString(4), cursor.getString(5) ?: "")
        }
        return rows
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

    fun weightHistory(catId: Long): List<Float> {
        val rows = mutableListOf<Float>()
        readableDatabase.rawQuery("SELECT value FROM entries WHERE cat_id=? AND kind='Waga' ORDER BY id ASC", arrayOf(catId.toString())).use { c ->
            while (c.moveToNext()) {
                val number = Regex("[0-9]+(?:[,.][0-9]+)?").find(c.getString(0))?.value?.replace(',', '.')?.toFloatOrNull()
                if (number != null) rows += number
            }
        }
        return rows
    }

    fun weightMeasurements(catId: Long): List<WeightMeasurement> {
        val rows = mutableListOf<WeightMeasurement>()
        readableDatabase.rawQuery("SELECT created_at,value FROM entries WHERE cat_id=? AND kind='Waga' ORDER BY id ASC", arrayOf(catId.toString())).use { c ->
            while (c.moveToNext()) {
                val number = Regex("[0-9]+(?:[,.][0-9]+)?").find(c.getString(1))?.value?.replace(',', '.')?.toFloatOrNull()
                if (number != null) rows += WeightMeasurement(c.getString(0).take(10), number)
            }
        }
        return rows
    }

    fun exportCatProfile(catId: Long): File {
        val cat = cats().firstOrNull { it.id == catId } ?: throw IllegalArgumentException("Nie znaleziono profilu kota.")
        val exportDir = File(appContext.cacheDir, "shared_profiles").apply { mkdirs() }
        val output = File(exportDir, "Koci-Swiat-${cat.name.replace(Regex("[^A-Za-z0-9_-]"), "_")}-profil.zip")
        fun json(value: String): String = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\""
        val media = mutableListOf<String>()
        ZipOutputStream(FileOutputStream(output)).use { zip ->
            fun addPhoto(path: String, entryName: String) {
                if (path.isBlank()) return
                try {
                    val uri = Uri.parse(path)
                    val input = if (uri.scheme == "content" || uri.scheme == "file") {
                        appContext.contentResolver.openInputStream(uri)
                    } else File(path).takeIf { it.exists() }?.let { FileInputStream(it) }
                    if (input != null) input.use {
                        zip.putNextEntry(ZipEntry(entryName))
                        it.copyTo(zip)
                        zip.closeEntry()
                        media += entryName
                    }
                } catch (_: Exception) { }
            }
            addPhoto(cat.photoPath, "zdjecia/kot.jpg")
            val entries = mutableListOf<String>()
            readableDatabase.rawQuery("SELECT kind,value,created_at FROM entries WHERE cat_id=? ORDER BY id", arrayOf(catId.toString())).use { c ->
                while (c.moveToNext()) entries += "{\"rodzaj\":${json(c.getString(0))},\"wartosc\":${json(c.getString(1))},\"data\":${json(c.getString(2))}}"
            }
            val remindersJson = mutableListOf<String>()
            readableDatabase.rawQuery("SELECT kind,title,date,time,lead_minutes FROM reminders WHERE cat_id=? ORDER BY date,time", arrayOf(catId.toString())).use { c ->
                while (c.moveToNext()) remindersJson += "{\"rodzaj\":${json(c.getString(0))},\"tytul\":${json(c.getString(1))},\"data\":${json(c.getString(2))},\"godzina\":${json(c.getString(3))},\"wyprzedzenie_min\":${c.getInt(4)}}"
            }
            val healthJson = mutableListOf<String>()
            readableDatabase.rawQuery("SELECT kind,date,details,photo_path FROM health_records WHERE cat_id=? ORDER BY date,id", arrayOf(catId.toString())).use { c ->
                var index = 0
                while (c.moveToNext()) {
                    val photoEntry = "zdjecia/ksiazeczka_${++index}.jpg"
                    addPhoto(c.getString(3) ?: "", photoEntry)
                    healthJson += "{\"rodzaj\":${json(c.getString(0))},\"data\":${json(c.getString(1))},\"opis\":${json(c.getString(2))},\"zalacznik\":${if (media.contains(photoEntry)) json(photoEntry) else "null"}}"
                }
            }
            val profile = """{
  "format": "Koci Świat - profil kota",
  "wersja": 1,
  "kot": {"imie":${json(cat.name)},"rasa":${json(cat.breed)},"data_urodzenia":${json(cat.birth)},"plec":${json(cat.gender)},"opis":${json(cat.notes)},"aktualna_waga":${json(cat.weight)},"data_miotu":${json(cat.litterDate)},"liczba_kociat":${cat.litterCount},"uwagi_o_miocie":${json(cat.litterNotes)},"zdjecie":${if (media.contains("zdjecia/kot.jpg")) json("zdjecia/kot.jpg") else "null"}},
  "historia": [${entries.joinToString(",")}],
  "przypomnienia": [${remindersJson.joinToString(",")}],
  "ksiazeczka_zdrowia": [${healthJson.joinToString(",")}]
}"""
            zip.putNextEntry(ZipEntry("profil-kota.json"))
            zip.write(profile.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("INFORMACJA.txt"))
            zip.write("Eksport profilu z aplikacji Koci Świat. Plik zawiera dane wybranego kota oraz dostępne załączniki. Nie zawiera danych innych kotów.".toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return output
    }


    fun importCatProfile(uri: Uri): Long {
        var jsonText: String? = null
        val importedPhotos = mutableMapOf<String, String>()
        val photoDir = File(appContext.filesDir, "imported_cat_photos").apply { mkdirs() }
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zip ->
                var profile: String? = null
                var entry = zip.nextEntry
                while (entry != null) {
                    when {
                        entry.name == "profil-kota.json" -> {
                            val bytes = zip.readBytes()
                            if (bytes.size > 2_000_000) throw IllegalArgumentException("Plik profilu jest zbyt duży.")
                            profile = String(bytes, Charsets.UTF_8)
                        }
                        entry.name.startsWith("zdjecia/") && !entry.isDirectory &&
                            entry.name.matches(Regex("zdjecia/[A-Za-z0-9_-]+\\.(jpg|jpeg|png|webp)", RegexOption.IGNORE_CASE)) -> {
                            val bytes = zip.readBytes()
                            if (bytes.size > 12_000_000) throw IllegalArgumentException("Załącznik zdjęciowy jest zbyt duży.")
                            val target = File(photoDir, "import_${System.currentTimeMillis()}_${File(entry.name).name}")
                            target.writeBytes(bytes)
                            importedPhotos[entry.name] = Uri.fromFile(target).toString()
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
                jsonText = profile ?: throw IllegalArgumentException("Nie znaleziono pliku profilu kota.")
            }
        } ?: throw IllegalArgumentException("Nie można odczytać wybranego pliku.")
        val root = org.json.JSONObject(jsonText ?: throw IllegalArgumentException("Nie znaleziono pliku profilu kota."))
        if (root.optString("format") != "Koci Świat - profil kota" || root.optInt("wersja") != 1)
            throw IllegalArgumentException("Ten plik nie jest obsługiwanym profilem Kociego Świata.")
        val catJson = root.getJSONObject("kot")
        val name = catJson.optString("imie").trim()
        if (name.isBlank()) throw IllegalArgumentException("Profil nie zawiera imienia kota.")
        fun photo(key: String): String = importedPhotos[catJson.optString(key)] ?: ""
        val catValues = ContentValues().apply {
            put("name", name); put("breed", catJson.optString("rasa")); put("birth", catJson.optString("data_urodzenia"))
            put("notes", catJson.optString("opis")); put("weight", catJson.optString("aktualna_waga"))
            put("gender", catJson.optString("plec")); put("photo_path", photo("zdjecie"))
            val gender = catJson.optString("plec")
            put("litter_date", if (gender == "Kotka") catJson.optString("data_miotu") else "")
            put("litter_count", if (gender == "Kotka") catJson.optInt("liczba_kociat") else 0)
            put("litter_notes", if (gender == "Kotka") catJson.optString("uwagi_o_miocie") else "")
        }
        val database = writableDatabase
        database.beginTransaction()
        try {
            val catId = database.insertOrThrow("cats", null, catValues)
            val history = root.optJSONArray("historia") ?: org.json.JSONArray()
            for (i in 0 until history.length()) {
                val item = history.getJSONObject(i)
                val values = ContentValues().apply {
                    put("cat_id", catId); put("kind", item.optString("rodzaj")); put("value", item.optString("wartosc"))
                    put("created_at", item.optString("data"))
                }
                database.insertOrThrow("entries", null, values)
            }
            val reminders = root.optJSONArray("przypomnienia") ?: org.json.JSONArray()
            for (i in 0 until reminders.length()) {
                val item = reminders.getJSONObject(i)
                val values = ContentValues().apply {
                    put("cat_id", catId); put("kind", item.optString("rodzaj")); put("title", item.optString("tytul"))
                    put("date", item.optString("data")); put("time", item.optString("godzina"))
                    put("lead_minutes", item.optInt("wyprzedzenie_min", 1440)); put("notified", 0)
                }
                database.insertOrThrow("reminders", null, values)
            }
            val health = root.optJSONArray("ksiazeczka_zdrowia") ?: org.json.JSONArray()
            for (i in 0 until health.length()) {
                val item = health.getJSONObject(i)
                val attachment = importedPhotos[item.optString("zalacznik")] ?: ""
                val values = ContentValues().apply {
                    put("cat_id", catId); put("kind", item.optString("rodzaj")); put("date", item.optString("data"))
                    put("details", item.optString("opis")); put("photo_path", attachment)
                }
                database.insertOrThrow("health_records", null, values)
            }
            database.setTransactionSuccessful()
            return catId
        } finally {
            database.endTransaction()
        }
    }

}
