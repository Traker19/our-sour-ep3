
package com.example.myapplication.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        IngredienteEntity::class,
        ProductoEntity::class,
        RecetaEntity::class,
        ConsultaRecetaEntity::class,
        ApiCacheEntity::class,
        UsuarioEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class OurSourDatabase : RoomDatabase() {

    // DAO DE INGREDIENTES
    abstract fun ingredienteDao(): IngredienteDao

    // DAO DE PRODUCTOS
    abstract fun productoDao(): ProductoDao

    // DAO DE RECETAS
    abstract fun recetaDao(): RecetaDao

    // DAO DE CONSULTAS DE RECETAS
    abstract fun consultaRecetaDao(): ConsultaRecetaDao

    abstract fun usuarioDao(): UsuarioDao

    abstract fun apiCacheDao(): ApiCacheDao

    companion object {
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS api_cache (cacheKey TEXT NOT NULL PRIMARY KEY, json TEXT NOT NULL)")
                db.execSQL("ALTER TABLE productos ADD COLUMN descripcion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE productos ADD COLUMN disponible INTEGER NOT NULL DEFAULT 1")
            }
        }


        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `usuarios_locales` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `correo` TEXT NOT NULL,
                        `salt` TEXT NOT NULL,
                        `hashContrasena` TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }


        // MIGRACIÓN 1 A 2: PRODUCTOS
        val MIGRATION_1_2 = object : Migration(1, 2) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `productos` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `precio` INTEGER NOT NULL,
                        `stock` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        // MIGRACIÓN 2 A 3: RECETAS
        val MIGRATION_2_3 = object : Migration(2, 3) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recetas` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nombre` TEXT NOT NULL,
                        `ingredientes` TEXT NOT NULL,
                        `preparacion` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        // MIGRACIÓN 3 A 4: CONSULTAS DE RECETAS
        val MIGRATION_3_4 = object : Migration(3, 4) {

            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `consultas_recetas` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recetaId` INTEGER NOT NULL,
                        `fechaConsulta` INTEGER NOT NULL,
                        FOREIGN KEY(`recetaId`)
                            REFERENCES `recetas`(`id`)
                            ON UPDATE NO ACTION
                            ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS
                    `index_consultas_recetas_recetaId`
                    ON `consultas_recetas` (`recetaId`)
                    """.trimIndent()
                )
            }
        }
    }
}
