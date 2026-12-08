package com.ebarbozadev.retime.shared

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.room.Room
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File
import java.io.FileNotFoundException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The encrypted database is created separately from the original. The original is
 * removed only after the encrypted copy has been checked and Room has opened it.
 */
object AndroidDatabase {
    private const val KEY_ALIAS = "retime.database.wrap.v1"
    private const val KEY_FILE = "retime.database.key"
    private const val SECURE_NAME = "retime-secure.db"
    @Volatile private var instance: ReTimeDatabase? = null

    fun dao(context: Context): ReTimeDao = (instance ?: synchronized(this) {
        instance ?: open(context.applicationContext).also { instance = it }
    }).dao()

    private fun open(context: Context): ReTimeDatabase {
        System.loadLibrary("sqlcipher")
        val original = context.getDatabasePath("retime.db")
        val encrypted = context.getDatabasePath(SECURE_NAME)
        val temporary = context.getDatabasePath("$SECURE_NAME.migrating")
        if (!original.exists() && !encrypted.exists()) {
            val recoveryFiles = listOf("-wal", "-journal").map { File(original.path + it) }
            check(recoveryFiles.none { it.exists() && it.length() > 0 }) {
                "Original database is missing but recovery files remain"
            }
        }
        val key = loadOrCreateKey(context, encrypted.exists())
        try {
            if (!encrypted.exists() && original.exists()) {
                migrate(original, temporary, encrypted, key)
            }
            // A previous process may have stopped after committing the encrypted
            // file. Never discard a subsequently changed legacy database.
            if (original.exists() && encrypted.exists()) verifyLegacyCopy(original, encrypted, key)
            val database = Room.databaseBuilder<ReTimeDatabase>(context, encrypted.absolutePath)
                .openHelperFactory(SupportOpenHelperFactory(key.copyOf(), null, false))
                .build()
            try {
                // Force schema and key validation before deleting the original.
                database.openHelper.writableDatabase.query("SELECT count(*) FROM room_master_table").use {
                    check(it.moveToFirst())
                }
                if (original.exists()) {
                    check(context.deleteDatabase("retime.db")) { "Could not remove the original database" }
                }
                // Recover cleanup if the process stopped between removing the main
                // plaintext file and its journal files.
                listOf("-wal", "-shm", "-journal").map { File(original.path + it) }
                    .forEach { if (it.exists()) check(it.delete()) { "Could not remove an old database journal" } }
                return database
            } catch (error: Throwable) {
                database.close()
                throw error
            }
        } finally {
            key.fill(0)
        }
    }

    private fun loadOrCreateKey(context: Context, encryptedExists: Boolean): ByteArray {
        val keyFile = AtomicFile(File(context.noBackupFilesDir, KEY_FILE))
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existingData = try { keyFile.readFully() } catch (_: FileNotFoundException) { null }
        if (existingData == null) {
            check(!encryptedExists) { "Database key is missing" }
            val wrappingKey = (store.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
                val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
                generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
                generator.generateKey()
            }
            val secret = ByteArray(32).also { SecureRandom().nextBytes(it) }
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, wrappingKey)
                val data = cipher.iv + cipher.doFinal(secret)
                val stream = keyFile.startWrite()
                try { stream.write(data); keyFile.finishWrite(stream) }
                catch (error: Throwable) { keyFile.failWrite(stream); throw error }
            } finally { secret.fill(0) }
        }
        val wrappingKey = store.getKey(KEY_ALIAS, null) as? SecretKey ?: error("Database key is unavailable")
        val data = existingData ?: keyFile.readFully()
        check(data.size == 60) { "Invalid database key file" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(128, data.copyOfRange(0, 12)))
        return cipher.doFinal(data, 12, data.size - 12)
    }

    internal fun migrate(original: File, temporary: File, encrypted: File, key: ByteArray) {
        // An interrupted export is never used as the final database.
        listOf(temporary, File(temporary.path + "-wal"), File(temporary.path + "-shm"), File(temporary.path + "-journal"))
            .forEach { if (it.exists()) check(it.delete()) }
        encrypted.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(temporary, key, null, null, null)
        try {
            db.execSQL("ATTACH DATABASE ? AS legacy KEY ''", arrayOf(original.absolutePath))
            db.rawQuery("SELECT sqlcipher_export('main', 'legacy')", emptyArray<String>()).use { check(it.moveToFirst()) }
            val version = db.rawQuery("PRAGMA legacy.user_version", emptyArray<String>()).use {
                check(it.moveToFirst()); it.getInt(0)
            }
            db.execSQL("PRAGMA user_version = $version")
            compareAttachedLegacy(db)
            db.execSQL("DETACH DATABASE legacy")
            db.rawQuery("PRAGMA integrity_check", emptyArray<String>()).use {
                check(it.moveToFirst() && it.getString(0) == "ok") { "Encrypted database integrity check failed" }
            }
        } finally {
            db.close()
        }
        SQLiteDatabase.openDatabase(temporary.path, key, null, SQLiteDatabase.OPEN_READONLY, null).use { verified ->
            verified.rawQuery("PRAGMA cipher_integrity_check", emptyArray<String>()).use {
                check(!it.moveToFirst()) { "Encrypted database authentication check failed" }
            }
            verified.rawQuery("SELECT count(*) FROM room_master_table", emptyArray<String>()).use {
                check(it.moveToFirst())
            }
        }
        check(!encrypted.exists() && temporary.renameTo(encrypted)) { "Could not commit encrypted database" }
    }

    internal fun verifyLegacyCopy(original: File, encrypted: File, key: ByteArray) {
        SQLiteDatabase.openDatabase(encrypted.path, key, null, SQLiteDatabase.OPEN_READWRITE, null).use { db ->
            db.execSQL("ATTACH DATABASE ? AS legacy KEY ''", arrayOf(original.absolutePath))
            try {
                compareAttachedLegacy(db)
            } finally {
                db.execSQL("DETACH DATABASE legacy")
            }
        }
    }

    private fun compareAttachedLegacy(db: SQLiteDatabase) {
        fun version(schema: String) = db.rawQuery("PRAGMA $schema.user_version", emptyArray<String>()).use {
            check(it.moveToFirst()); it.getInt(0)
        }
        check(version("legacy") == version("main")) { "Database migration version mismatch" }
        val tables = db.rawQuery("SELECT name FROM legacy.sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' ORDER BY name", emptyArray<String>()).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }
        check("room_master_table" in tables)
        for (table in tables) {
            val quoted = "\"" + table.replace("\"", "\"\"") + "\""
            fun count(schema: String): Long = db.rawQuery("SELECT count(*) FROM $schema.$quoted", emptyArray<String>()).use {
                check(it.moveToFirst()); it.getLong(0)
            }
            check(count("legacy") == count("main")) { "Database migration count mismatch" }
            fun difference(first: String, second: String): Boolean =
                db.rawQuery("SELECT * FROM $first.$quoted EXCEPT SELECT * FROM $second.$quoted LIMIT 1", emptyArray<String>()).use {
                    it.moveToFirst()
                }
            check(!difference("legacy", "main") && !difference("main", "legacy")) {
                "Database migration content mismatch"
            }
        }
    }
}
