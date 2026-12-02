package io.appfactory.kerfcraft.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface WorkshopBackupDao {
    @Query("SELECT * FROM cut_parts ORDER BY id ASC")
    suspend fun getAllPartsOnce(): List<CutPartEntity>

    @Query("SELECT * FROM offcut_items ORDER BY id DESC")
    suspend fun getOffcutsOnce(): List<OffcutItemEntity>

    @Query("SELECT * FROM lumber_items ORDER BY id DESC")
    suspend fun getLumberItemsOnce(): List<LumberItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOffcuts(entities: List<OffcutItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLumberItems(entities: List<LumberItemEntity>)

    @Query("DELETE FROM cut_parts")
    suspend fun clearAllParts()

    @Query("DELETE FROM cut_projects")
    suspend fun clearAllProjects()

    @Query("DELETE FROM offcut_items")
    suspend fun clearAllOffcuts()

    @Query("DELETE FROM lumber_items")
    suspend fun clearAllLumberItems()
}
