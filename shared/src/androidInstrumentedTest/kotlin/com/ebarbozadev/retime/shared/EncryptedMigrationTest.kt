package com.ebarbozadev.retime.shared

import android.database.sqlite.SQLiteDatabase as PlainDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class EncryptedMigrationTest {
    @Test fun appDatabaseMigratesExistingRoomDataWithKeystore() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.ebarbozadev.retime.shared.test", context.packageName)
        val original = context.getDatabasePath("retime.db")
        val secure = context.getDatabasePath("retime-secure.db")
        assertFalse("Test requires a fresh isolated application", original.exists() || secure.exists())
        val legacy = buildLocalDatabase(Room.databaseBuilder<ReTimeDatabase>(context, original.absolutePath))
        try {
            legacy.dao().putMeta(MetaRecord("migration-test", "preserved"))
            legacy.dao().saveGoal(GoalRecord("goal-test", "Meta sintética", 90))
        } finally {
            legacy.close()
        }
        val migrated = AndroidDatabase.dao(context)
        assertEquals("preserved", migrated.meta("migration-test"))
        assertEquals(90, migrated.goals().single().targetMinutes)
        assertTrue(secure.exists())
        assertFalse(original.exists())
        assertTrue(File(context.noBackupFilesDir, "retime.database.key").exists())
    }

    @Test fun existingRoomDatabaseOpensWithEncryptedDriverAndPreservesRecords() = runBlocking {
        System.loadLibrary("sqlcipher")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, UUID.randomUUID().toString())
        check(directory.mkdir())
        val source = File(directory, "source.db")
        val temporary = File(directory, "temporary.db")
        val destination = File(directory, "encrypted.db")
        val key = ByteArray(32) { (it + 3).toByte() }
        try {
            val original = buildLocalDatabase(Room.databaseBuilder<ReTimeDatabase>(context, source.absolutePath))
            try {
                original.dao().saveSettings(AppSettingsRecord("example.app", "Redes sociais", "Lazer"))
                original.dao().putMeta(MetaRecord("fixture", "valor preservado"))
                original.dao().saveGoal(GoalRecord("goal-1", "Meta", 60))
            } finally {
                original.close()
            }
            AndroidDatabase.migrate(source, temporary, destination, key)
            val encrypted = Room.databaseBuilder<ReTimeDatabase>(context, destination.absolutePath)
                .openHelperFactory(SupportOpenHelperFactory(key.copyOf(), null, false))
                .build()
            try {
                assertEquals("valor preservado", encrypted.dao().meta("fixture"))
                assertEquals("Redes sociais", encrypted.dao().settings().single().category)
                assertEquals(60, encrypted.dao().goals().single().targetMinutes)
            } finally {
                encrypted.close()
            }
            assertTrue(source.exists())
        } finally {
            directory.listFiles()?.forEach { it.delete() }
            directory.delete()
        }
    }

    @Test fun copiesWalDataAndKeepsPlaintextUntilCallerCommits() {
        System.loadLibrary("sqlcipher")
        val directory = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, UUID.randomUUID().toString())
        check(directory.mkdir())
        val source = File(directory, "source.db")
        val temporary = File(directory, "temporary.db")
        val destination = File(directory, "encrypted.db")
        val key = ByteArray(32) { (it + 1).toByte() }
        val plain = PlainDatabase.openOrCreateDatabase(source, null)
        try {
            plain.enableWriteAheadLogging()
            plain.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
            plain.execSQL("INSERT INTO room_master_table VALUES(42, 'fixture')")
            plain.execSQL("CREATE TABLE example (id INTEGER PRIMARY KEY, value TEXT)")
            plain.execSQL("INSERT INTO example VALUES(1, 'dados no WAL')")
            plain.version = 1
            temporary.writeText("interrupted export")
            File(temporary.path + "-journal").writeText("interrupted journal")
            AndroidDatabase.migrate(source, temporary, destination, key)
            AndroidDatabase.verifyLegacyCopy(source, destination, key)
            plain.execSQL("INSERT INTO example VALUES(2, 'alteração após interrupção')")
            plain.close()
            try {
                AndroidDatabase.verifyLegacyCopy(source, destination, key)
                fail("A changed original must not be discarded")
            } catch (_: IllegalStateException) {
                assertTrue(source.exists())
                assertTrue(destination.exists())
            }
            assertTrue(source.exists())
            assertTrue(destination.exists())
            assertFalse(temporary.exists())
            assertFalse(destination.inputStream().use { stream ->
                val header = ByteArray(15)
                stream.read(header) == header.size && String(header, Charsets.US_ASCII) == "SQLite format 3"
            })
            SQLiteDatabase.openDatabase(destination.path, key, null, SQLiteDatabase.OPEN_READONLY, null).use { encrypted ->
                encrypted.rawQuery("SELECT value FROM example WHERE id=1", emptyArray<String>()).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("dados no WAL", cursor.getString(0))
                }
                assertEquals(1, encrypted.version)
            }
            var openedWithWrongKey = false
            try {
                SQLiteDatabase.openDatabase(destination.path, ByteArray(32) { 9 }, null, SQLiteDatabase.OPEN_READONLY, null).use { wrong ->
                    wrong.rawQuery("SELECT count(*) FROM example", emptyArray<String>()).use { it.moveToFirst() }
                    openedWithWrongKey = true
                }
            } catch (_: Exception) {
                // An unreadable database is the expected outcome for a different key.
            }
            assertFalse("A different key must not read the encrypted database", openedWithWrongKey)
        } finally {
            plain.close()
            directory.listFiles()?.forEach { it.delete() }
            directory.delete()
        }
    }

    @Test fun invalidSourceDoesNotReplaceOrDeleteOriginal() {
        System.loadLibrary("sqlcipher")
        val directory = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, UUID.randomUUID().toString())
        check(directory.mkdir())
        val source = File(directory, "source.db").apply { writeText("not a database") }
        val destination = File(directory, "encrypted.db")
        try {
            try {
                AndroidDatabase.migrate(source, File(directory, "temporary.db"), destination, ByteArray(32) { 7 })
                fail("Invalid source should fail")
            } catch (_: Exception) {
                assertEquals("not a database", source.readText())
                assertFalse(destination.exists())
            }
        } finally {
            directory.listFiles()?.forEach { it.delete() }
            directory.delete()
        }
    }
}
