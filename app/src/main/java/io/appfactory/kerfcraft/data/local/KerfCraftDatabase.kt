package io.appfactory.kerfcraft.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CutProjectEntity::class,
        CutPartEntity::class,
        OffcutItemEntity::class,
        LumberItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class KerfCraftDatabase : RoomDatabase() {
    abstract fun cutProjectDao(): CutProjectDao

    abstract fun workshopInventoryDao(): WorkshopInventoryDao

    abstract fun workshopBackupDao(): WorkshopBackupDao

    companion object {
        private const val DB_NAME = "kerf_craft.db"

        fun create(context: Context): KerfCraftDatabase = Room
            .databaseBuilder(
                context.applicationContext,
                KerfCraftDatabase::class.java,
                DB_NAME,
            ).build()
    }
}
