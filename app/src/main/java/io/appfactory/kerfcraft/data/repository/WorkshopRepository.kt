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
import kotlinx.coroutines.flow.first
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

    suspend fun addOffcut(offcut: OffcutItem): Long {
        val sanitized = requireNotNull(sanitizeOffcut(offcut)) { "Invalid offcut dimensions or quantity." }
        return inventoryDao.insertOffcut(sanitized.copy(id = 0L).toEntity())
    }

    suspend fun deleteOffcut(offcutId: Long) {
        inventoryDao.deleteOffcut(offcutId)
    }

    suspend fun addLumberItem(item: LumberLineItem): Long {
        val sanitized = requireNotNull(sanitizeLumber(item)) { "Invalid lumber item dimensions or quantity." }
        return inventoryDao.insertLumberItem(sanitized.copy(id = 0L).toEntity())
    }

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

    suspend fun createProject(project: CutProject): Long = projectDao.insertProject(
        sanitizeProject(project).copy(id = 0L, updatedAtMillis = System.currentTimeMillis()).toEntity(),
    )

    suspend fun updateProject(project: CutProject) {
        projectDao.updateProject(
            sanitizeProject(project).copy(updatedAtMillis = System.currentTimeMillis()).toEntity(),
        )
    }

    suspend fun savePart(part: CutPart): Long {
        val sanitized = requireNotNull(sanitizePart(part)) { "Invalid cut part dimensions or quantity." }
        return projectDao.insertPart(sanitized.toEntity())
    }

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
            partCount = parts.sumOf { it.quantity.coerceIn(0, MAX_ITEM_QUANTITY) },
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
            schemaVersion = SUPPORTED_BACKUP_SCHEMA_VERSION,
            exportedAtMillis = nowMillis,
            projects = projects,
            parts = parts,
            offcuts = offcuts,
            lumberItems = lumberItems,
        )
    }

    suspend fun restoreBackupPayload(payload: WorkshopBackupPayload): Long? {
        validateBackupPayload(payload)
        if (payload.projects.isEmpty()) return null
        val bDao = checkNotNull(backupDao) { "Backup DAO unavailable." }
        val sanitizedProjects = payload.projects.map { it to sanitizeProject(it) }
        val sanitizedParts = payload.parts.mapNotNull { part -> sanitizePart(part)?.let { part.projectId to it } }
        val sanitizedOffcuts = payload.offcuts.mapNotNull(::sanitizeOffcut)
        val sanitizedLumber = payload.lumberItems.mapNotNull(::sanitizeLumber)

        var firstProjectId: Long? = null
        runInTransaction {
            bDao.clearAllParts()
            bDao.clearAllProjects()
            bDao.clearAllOffcuts()
            bDao.clearAllLumberItems()

            val projectIdMap = mutableMapOf<Long, Long>()
            sanitizedProjects.forEach { (original, cleanProject) ->
                val newId = projectDao.insertProject(cleanProject.copy(id = 0L).toEntity())
                projectIdMap[original.id] = newId
                if (firstProjectId == null) firstProjectId = newId
            }

            val remappedParts =
                sanitizedParts.map { (origProjectId, cleanPart) ->
                    val targetProjectId = checkNotNull(projectIdMap[origProjectId]) {
                        "Missing mapped project ID for $origProjectId"
                    }
                    cleanPart.copy(id = 0L, projectId = targetProjectId).toEntity()
                }
            if (remappedParts.isNotEmpty()) {
                projectDao.insertParts(remappedParts)
            }
            if (sanitizedOffcuts.isNotEmpty()) {
                bDao.insertOffcuts(sanitizedOffcuts.map { it.copy(id = 0L).toEntity() })
            }
            if (sanitizedLumber.isNotEmpty()) {
                bDao.insertLumberItems(sanitizedLumber.map { it.copy(id = 0L).toEntity() })
            }
        }
        return firstProjectId
    }

    companion object {
        const val SUPPORTED_BACKUP_SCHEMA_VERSION = 1
        const val MAX_BACKUP_PROJECTS = 200
        const val MAX_BACKUP_PARTS = 2_000
        const val MAX_BACKUP_OFFCUTS = 1_000
        const val MAX_BACKUP_LUMBER = 1_000
        const val MAX_ITEM_QUANTITY = 500
        const val MAX_TEXT_LENGTH = 200
        const val MAX_NOTES_LENGTH = 2_000
    }
}

suspend fun WorkshopRepository.getActiveProject(preferredProjectId: Long?): CutProject? {
    ensureSeeded()
    val projects = observeProjects().first()
    return projects.firstOrNull { it.id == preferredProjectId } ?: projects.firstOrNull()
}

private fun validateBackupPayload(payload: WorkshopBackupPayload) {
    require(payload.schemaVersion == WorkshopRepository.SUPPORTED_BACKUP_SCHEMA_VERSION) {
        "Unsupported backup schema version: ${payload.schemaVersion}"
    }
    require(payload.projects.size <= WorkshopRepository.MAX_BACKUP_PROJECTS) { "Backup exceeds project limit." }
    require(payload.parts.size <= WorkshopRepository.MAX_BACKUP_PARTS) { "Backup exceeds part limit." }
    val totalInstances = payload.parts.sumOf { it.quantity.coerceIn(0, WorkshopRepository.MAX_ITEM_QUANTITY).toLong() }
    require(totalInstances <= GuillotineCutOptimizer.MAX_TOTAL_INSTANCES.toLong()) {
        "Backup exceeds total expanded part instance limit."
    }
    require(payload.offcuts.size <= WorkshopRepository.MAX_BACKUP_OFFCUTS) { "Backup exceeds offcut limit." }
    require(payload.lumberItems.size <= WorkshopRepository.MAX_BACKUP_LUMBER) { "Backup exceeds lumber limit." }
    val projectIds = payload.projects.map { it.id }.toSet()
    require(payload.parts.all { it.projectId in projectIds }) {
        "Backup contains part referencing a missing project."
    }
}
