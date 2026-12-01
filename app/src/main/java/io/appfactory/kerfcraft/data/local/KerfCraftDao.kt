package io.appfactory.kerfcraft.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KerfCraftDao {
    @Query("SELECT * FROM cut_projects ORDER BY updatedAtMillis DESC")
    fun observeProjects(): Flow<List<CutProjectEntity>>

    @Query("SELECT * FROM cut_projects ORDER BY updatedAtMillis DESC")
    suspend fun getProjectsOnce(): List<CutProjectEntity>

    @Query("SELECT COUNT(*) FROM cut_projects")
    suspend fun countProjects(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(entity: CutProjectEntity): Long

    @Update
    suspend fun updateProject(entity: CutProjectEntity)

    @Query("DELETE FROM cut_projects WHERE id = :projectId")
    suspend fun deleteProject(projectId: Long)

    @Query("SELECT * FROM cut_parts WHERE projectId = :projectId ORDER BY id ASC")
    fun observePartsForProject(projectId: Long): Flow<List<CutPartEntity>>

    @Query("SELECT * FROM cut_parts WHERE projectId = :projectId ORDER BY id ASC")
    suspend fun getPartsForProjectOnce(projectId: Long): List<CutPartEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPart(entity: CutPartEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParts(entities: List<CutPartEntity>)

    @Update
    suspend fun updatePart(entity: CutPartEntity)

    @Query("DELETE FROM cut_parts WHERE id = :partId")
    suspend fun deletePart(partId: Long)

    @Query("SELECT * FROM offcut_items ORDER BY id DESC")
    fun observeOffcuts(): Flow<List<OffcutItemEntity>>

    @Query("SELECT * FROM offcut_items ORDER BY id DESC")
    suspend fun getOffcutsOnce(): List<OffcutItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOffcut(entity: OffcutItemEntity): Long

    @Query("DELETE FROM offcut_items WHERE id = :offcutId")
    suspend fun deleteOffcut(offcutId: Long)

    @Query("SELECT * FROM lumber_items ORDER BY id DESC")
    fun observeLumberItems(): Flow<List<LumberItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLumberItem(entity: LumberItemEntity): Long

    @Query("DELETE FROM lumber_items WHERE id = :itemId")
    suspend fun deleteLumberItem(itemId: Long)
}
