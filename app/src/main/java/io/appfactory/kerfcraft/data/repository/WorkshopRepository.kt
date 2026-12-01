package io.appfactory.kerfcraft.data.repository

import io.appfactory.kerfcraft.data.local.KerfCraftDao
import io.appfactory.kerfcraft.data.local.toEntity
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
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

class WorkshopRepository(
    private val dao: KerfCraftDao,
    private val optimizer: GuillotineCutOptimizer = GuillotineCutOptimizer(),
) {
    fun observeProjects(): Flow<List<CutProject>> =
        dao.observeProjects().map { list -> list.map { it.toDomain() } }

    fun observeParts(projectId: Long): Flow<List<CutPart>> =
        dao.observePartsForProject(projectId).map { list -> list.map { it.toDomain() } }

    fun observeOffcuts(): Flow<List<OffcutItem>> =
        dao.observeOffcuts().map { list -> list.map { it.toDomain() } }

    fun observeLumberItems(): Flow<List<LumberLineItem>> =
        dao.observeLumberItems().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        if (dao.countProjects() > 0) return
        val now = System.currentTimeMillis()
        val (bookshelf, bookshelfParts) = WorkshopTemplates.starterBookshelfProject(now)
        val bookshelfId = dao.insertProject(bookshelf.copy(id = 0L).toEntity())
        dao.insertParts(bookshelfParts.map { it.copy(id = 0L, projectId = bookshelfId).toEntity() })

        val (cabinet, cabinetParts) = WorkshopTemplates.starterWallCabinetProject(now)
        val cabinetId = dao.insertProject(cabinet.copy(id = 0L).toEntity())
        dao.insertParts(cabinetParts.map { it.copy(id = 0L, projectId = cabinetId).toEntity() })

        WorkshopTemplates.starterOffcuts().forEach { dao.insertOffcut(it.toEntity()) }
        WorkshopTemplates.starterLumberItems().forEach { dao.insertLumberItem(it.toEntity()) }
    }

    suspend fun createProject(project: CutProject): Long =
        dao.insertProject(project.copy(id = 0L, updatedAtMillis = System.currentTimeMillis()).toEntity())

    suspend fun updateProject(project: CutProject) {
        dao.updateProject(project.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProject(projectId)
    }

    suspend fun savePart(part: CutPart): Long =
        if (part.id == 0L) {
            dao.insertPart(part.toEntity())
        } else {
            dao.updatePart(part.toEntity())
            part.id
        }

    suspend fun deletePart(partId: Long) {
        dao.deletePart(partId)
    }

    suspend fun addOffcut(offcut: OffcutItem): Long =
        dao.insertOffcut(offcut.copy(id = 0L).toEntity())

    suspend fun deleteOffcut(offcutId: Long) {
        dao.deleteOffcut(offcutId)
    }

    suspend fun addLumberItem(item: LumberLineItem): Long =
        dao.insertLumberItem(item.copy(id = 0L).toEntity())

    suspend fun deleteLumberItem(itemId: Long) {
        dao.deleteLumberItem(itemId)
    }

    suspend fun snapshotForWidget(activeProjectId: Long? = null): WidgetCutSnapshot {
        ensureSeeded()
        val projects = dao.getProjectsOnce().map { it.toDomain() }
        val target =
            projects.firstOrNull { it.id == activeProjectId }
                ?: projects.firstOrNull()
                ?: return WidgetCutSnapshot(
                    projectName = "KerfCraft",
                    materialName = "No active project",
                    sheetCount = 0,
                    partCount = 0,
                    yieldPercent = 0.0,
                    wastePercent = 0.0,
                )
        val parts = dao.getPartsForProjectOnce(target.id).map { it.toDomain() }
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
}
