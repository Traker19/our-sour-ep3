package com.example.myapplication

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.data.local.*
import com.example.myapplication.data.remote.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PersistenceTest {
    @Test fun frequentSelectionSurvivesRoomReopenAndIsolatedUsers() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "ep3-test-${UUID.randomUUID()}.db"
        fun open() = Room.databaseBuilder(context, OurSourDatabase::class.java, name).build()
        var database = open()
        try {
            var repository = AppRepository(ApiClient.create("http://10.0.2.2:8081/", MemorySession()), RoomCache(database.apiCacheDao()))
            repository.saveSelection(7, listOf(2, 3, 2)); repository.saveSelection(8, listOf(9))
            database.close(); database = open()
            repository = AppRepository(ApiClient.create("http://10.0.2.2:8081/", MemorySession()), RoomCache(database.apiCacheDao()))
            assertEquals(listOf(2L, 3L), repository.selection(7))
            assertEquals(listOf(9L), repository.selection(8))
        } finally { database.close(); context.deleteDatabase(name) }
    }
    @Test fun migrationFiveToSixRetainsLegacyRowsAndAddsCache() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "ep3-migration-${UUID.randomUUID()}.db"
        context.getDatabasePath(name).parentFile!!.mkdirs()
        val old = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null)
        old.execSQL("CREATE TABLE Ingredientes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nombre TEXT NOT NULL)")
        old.execSQL("CREATE TABLE productos (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nombre TEXT NOT NULL, precio INTEGER NOT NULL, stock INTEGER NOT NULL)")
        old.execSQL("CREATE TABLE recetas (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nombre TEXT NOT NULL, ingredientes TEXT NOT NULL, preparacion TEXT NOT NULL)")
        old.execSQL("CREATE TABLE consultas_recetas (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, recetaId INTEGER NOT NULL, fechaConsulta INTEGER NOT NULL, FOREIGN KEY(recetaId) REFERENCES recetas(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        old.execSQL("CREATE INDEX index_consultas_recetas_recetaId ON consultas_recetas(recetaId)")
        old.execSQL("CREATE TABLE usuarios_locales (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, nombre TEXT NOT NULL, correo TEXT NOT NULL, salt TEXT NOT NULL, hashContrasena TEXT NOT NULL)")
        old.execSQL("INSERT INTO productos VALUES (71, 'Producto ficticio sin alcohol', 1200, 9)")
        old.version = 5; old.close()
        val database = Room.databaseBuilder(context, OurSourDatabase::class.java, name)
            .addMigrations(OurSourDatabase.MIGRATION_5_6).build()
        try {
            assertEquals(9, database.productoDao().obtenerProductoPorId(71)?.stock)
            assertEquals("", database.productoDao().obtenerProductoPorId(71)?.descripcion)
            database.apiCacheDao().put(ApiCacheEntity("selection:7", "[2,3]"))
            assertEquals("[2,3]", database.apiCacheDao().get("selection:7"))
        } finally { database.close(); context.deleteDatabase(name) }
    }
    @Test fun keystoreSessionRestoresCiphertextAndClears() {
        val real = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(real.cacheDir, "ep3-session-test-${UUID.randomUUID()}").apply { mkdirs() }
        val isolated = object : ContextWrapper(real) { override fun getNoBackupFilesDir() = dir }
        try {
            val session = Session("fictitious-test-token", "Bearer", 7, "Demo", "demo@example.test", "CLIENTE")
            KeystoreSession(isolated).save(session)
            assertFalse(File(dir, "ep3.session").readText().contains(session.token))
            assertEquals(session, KeystoreSession(isolated).read())
            KeystoreSession(isolated).clear()
            assertNull(KeystoreSession(isolated).read())
        } finally { dir.deleteRecursively() }
    }
}
