package com.group02.mobile.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.BufferedInputStream
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.GZIPInputStream

/**
 * Singleton helper that extracts `assets/nihonlish_content.db.bin` once per DB_VERSION
 * and provides a shared read-only SQLiteDatabase connection for all offline queries.
 *
 * Uses `.bin` extension instead of `.gz` so Android Gradle Plugin `mergeAssets`
 * does not auto-decompress and strip the file extension.
 */
object ContentDatabaseHelper {
    private const val ASSET_GZ = "nihonlish_content.db.bin"
    private const val DB_NAME = "nihonlish_content.db"
    private const val PREFS_NAME = "nihonlish_content_db_prefs"
    private const val KEY_VERSION = "installed_version"
    private const val DB_VERSION = 21
    private val SQLITE_MAGIC = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    @Volatile
    private var instance: SQLiteDatabase? = null

    private val lock = Any()

    fun getDatabase(context: Context): SQLiteDatabase {
        val existing = instance
        if (existing != null && existing.isOpen) return existing

        return synchronized(lock) {
            val recheck = instance
            if (recheck != null && recheck.isOpen) return@synchronized recheck

            val appCtx = context.applicationContext
            val dbFile = appCtx.getDatabasePath(DB_NAME)
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val installedVersion = prefs.getInt(KEY_VERSION, 0)

            if (!dbFile.exists() || dbFile.length() == 0L || installedVersion < DB_VERSION || !hasValidSqliteHeader(dbFile)) {
                extractDatabase(appCtx, dbFile)
                prefs.edit().putInt(KEY_VERSION, DB_VERSION).apply()
            }

            val opened = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
            )
            instance = opened
            opened
        }
    }

    private fun extractDatabase(context: Context, dbFile: File) {
        dbFile.parentFile?.mkdirs()
        val tmpFile = File(dbFile.parentFile, "$DB_NAME.tmp")
        if (tmpFile.exists()) tmpFile.delete()

        try {
            context.assets.open(ASSET_GZ).use { raw ->
                val buffered = BufferedInputStream(raw, 64 * 1024)
                buffered.mark(2)
                val b0 = buffered.read()
                val b1 = buffered.read()
                buffered.reset()

                val isGzip = (b0 == 0x1F && b1 == 0x8B)
                val source = if (isGzip) GZIPInputStream(buffered) else buffered
                source.use { input ->
                    tmpFile.outputStream().buffered(64 * 1024).use { out ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                }
            }

            if (!hasValidSqliteHeader(tmpFile)) {
                throw IllegalStateException("Extracted $DB_NAME has invalid SQLite header")
            }

            if (dbFile.exists() && !dbFile.delete()) {
                throw IllegalStateException("Cannot replace existing $DB_NAME")
            }
            if (!tmpFile.renameTo(dbFile)) {
                tmpFile.copyTo(dbFile, overwrite = true)
                tmpFile.delete()
            }
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            throw e
        }
    }

    private fun hasValidSqliteHeader(file: File): Boolean {
        if (!file.exists() || file.length() < SQLITE_MAGIC.size) return false
        return runCatching {
            val header = ByteArray(SQLITE_MAGIC.size)
            RandomAccessFile(file, "r").use { raf ->
                raf.readFully(header)
            }
            header.contentEquals(SQLITE_MAGIC)
        }.getOrDefault(false)
    }
}
