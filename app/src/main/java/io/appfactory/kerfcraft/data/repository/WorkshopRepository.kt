package io.appfactory.kerfcraft.data.repository

import io.appfactory.kerfcraft.data.local.CutProjectDao
import io.appfactory.kerfcraft.data.local.WorkshopBackupDao
import io.appfactory.kerfcraft.data.local.WorkshopInventoryDao
import io.appfactory.kerfcraft.data.local.toEntity
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.WorkshopBackupPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class WidgetCutSnapshot(
    val projectName: String,
    val materialName: String,
    val sheetCount: Int,
    val partCount: Int,
    val yieldPercent: Double,
    val wastePercent: Double,
)

class WorkshopInventoryRepository(private val inventoryDao: WorkshopInventoryDao) {
    fun observeOffcuts(): Flow<List<OffcutItem>> =
        inventoryDao.observeOffcuts().map { list -> list.map { it.toDomain() } }

    fun observeLumberItems(): Flow<List<LumberLineItem>> =
        inventoryDao.observeLumberItems().map { list -> list.map { it.toDomain() } }

    suspend fun addOffcut(offcut: OffcutItem): Long = inventoryDao.insertOffcut(offcut.copy(id = 0L).toEntity())

    suspend fun deleteOffcut(offcutId: Long) {
        inventoryDao.deleteOffcut(offcutId)
    }

    suspend fun addLumberItem(item: LumberLineItem): Long = inventoryDao.insertLumberItem(item.copy(id = 0L).toEntity())

    suspend fun deleteLumberItem(itemId: Long) {
        inventoryDao.deleteLumberItem(itemId)
    }
}

class WorkshopRepository(
    private val projectDao: CutProjectDao,
    private val inventoryDao: WorkshopInventoryDao,
    private val optimizer: GuillotineCutOptimizer = GuillotineCutOptimizer(),
    private val backupDao: WorkshopBackupDao? = null,
    private val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block -> block() },
) {
    val inventory: WorkshopInventoryRepository = WorkshopInventoryRepository(inventoryDao)

    fun observeProjects(): Flow<List<CutProject>> =
        projectDao.observeProjects().map { list -> list.map { it.toDomain() } }

    fun observeParts(projectId: Long): Flow<List<CutPart>> =
        projectDao.observePartsForProject(projectId).map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        if (projectDao.countProjects() > 0) return
        runInTransaction {
            if (projectDao.countProjects() == 0) {
                val now = System.currentTimeMillis()
                val (bookshelf, bookshelfParts) = WorkshopTemplates.starterBookshelfProject(now)
                val bookshelfId = projectDao.insertProject(bookshelf.copy(id = 0L).toEntity())
                projectDao.insertParts(bookshelfParts.map { it.copy(id = 0L, projectId = bookshelfId).toEntity() })

                val (cabinet, cabinetParts) = WorkshopTemplates.starterWallCabinetProject(now)
                val cabinetId = projectDao.insertProject(cabinet.copy(id = 0L).toEntity())
                projectDao.insertParts(cabinetParts.map { it.copy(id = 0L, projectId = cabinetId).toEntity() })

                WorkshopTemplates.starterOffcuts().forEach { inventoryDao.insertOffcut(it.toEntity()) }
                WorkshopTemplates.starterLumberItems().forEach { inventoryDao.insertLumberItem(it.toEntity()) }
            }
        }
    }

    suspend fun createProject(project: CutProject): Long =
        projectDao.insertProject(project.copy(id = 0L, updatedAtMillis = System.currentTimeMillis()).toEntity())

    suspend fun updateProject(project: CutProject) {
        projectDao.updateProject(project.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    suspend fun savePart(part: CutPart): Long = projectDao.insertPart(part.toEntity())

    suspend fun deletePart(partId: Long) {
        projectDao.deletePart(partId)
    }

    suspend fun snapshotForWidget(activeProjectId: Long? = null): WidgetCutSnapshot {
        ensureSeeded()
        val projects = projectDao.getProjectsOnce().map { it.toDomain() }
        val target =
            projects.firstOrNull { it.id == activeProjectId }
                ?: projects.firstOrNull()
                ?: return WidgetCutSnapshot("KerfCraft", "No active project", 0, 0, 0.0, 0.0)
        val parts = projectDao.getPartsForProjectOnce(target.id).map { it.toDomain() }
        val plan = optimizer.optimize(target, parts)
        return WidgetCutSnapshot(
            projectName = target.name,
            materialName = target.materialName,
            sheetCount = plan.sheets.size,
            partCount = parts.sumOf { it.quantity },
            yieldPercent = plan.yieldPercent,
            wastePercent = plan.wastePercent,
        )
    }

    suspend fun exportBackupPayload(nowMillis: Long = System.currentTimeMillis()): WorkshopBackupPayload {
        ensureSeeded()
        val bDao = checkNotNull(backupDao) { "Backup DAO unavailable." }
        val projects = projectDao.getProjectsOnce().map { it.toDomain() }
        val parts = bDao.getAllPartsOnce().map { it.toDomain() }
        val offcuts = bDao.getOffcutsOnce().map { it.toDomain() }
        val lumberItems = bDao.getLumberItemsOnce().map { it.toDomain() }
        return WorkshopBackupPayload(
            schemaVersion = 1,
            exportedAtMillis = nowMillis,
            projects = projects,
            parts = parts,
            offcuts = offcuts,
            lumberItems = lumberItems,
        )
    }

    suspend fun restoreBackupPayload(payload: WorkshopBackupPayload): Long? {
        if (payload.projects.isEmpty()) return null
        val bDao = checkNotNull(backupDao) { "Backup DAO unavailable." }
        var firstProjectId: Long? = null
        runInTransaction {
            bDao.clearAllParts()
            bDao.clearAllProjects()
            bDao.clearAllOffcuts()
            bDao.clearAllLumberItems()

            val projectIdMap = mutableMapOf<Long, Long>()
            payload.projects.forEach { project ->
                val newId = projectDao.insertProject(project.copy(id = 0L).toEntity())
                projectIdMap[project.id] = newId
                if (firstProjectId == null) firstProjectId = newId
            }

            val fallbackId = firstProjectId ?: 1L
            val remappedParts =
                payload.parts.map { part ->
                    val targetProjectId = projectIdMap[part.projectId] ?: fallbackId
                    part.copy(id = 0L, projectId = targetProjectId).toEntity()
                }
            if (remappedParts.isNotEmpty()) {
                projectDao.insertParts(remappedParts)
            }
            if (payload.offcuts.isNotEmpty()) {
                bDao.insertOffcuts(payload.offcuts.map { it.copy(id = 0L).toEntity() })
            }
            if (payload.lumberItems.isNotEmpty()) {
                bDao.insertLumberItems(payload.lumberItems.map { it.copy(id = 0L).toEntity() })
            }
        }
        return firstProjectId
    }
}
