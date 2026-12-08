package io.appfactory.kerfcraft

import androidx.room.Room
import androidx.room.withTransaction
import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.data.export.decodeBackupJson
import io.appfactory.kerfcraft.data.export.encodeBackupJson
import io.appfactory.kerfcraft.data.export.exportBackupJsonFile
import io.appfactory.kerfcraft.data.local.KerfCraftDatabase
import io.appfactory.kerfcraft.data.repository.WorkshopRepository
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.domain.model.WorkshopBackupPayload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.SerializationException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class BackupPayloadTest {
    private lateinit var dbExecutor: ExecutorService
    private lateinit var database: KerfCraftDatabase
    private lateinit var repository: WorkshopRepository
    private val exporter = CutListExporter()

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        dbExecutor = Executors.newSingleThreadExecutor()
        database = Room
            .inMemoryDatabaseBuilder(context, KerfCraftDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(dbExecutor)
            .setTransactionExecutor(dbExecutor)
            .build()
        repository = WorkshopRepository(
            projectDao = database.cutProjectDao(),
            inventoryDao = database.workshopInventoryDao(),
            optimizer = GuillotineCutOptimizer(),
            backupDao = database.workshopBackupDao(),
            runInTransaction = { block -> database.withTransaction { block() } },
        )
    }

    @After
    fun tearDown() {
        database.close()
        dbExecutor.shutdown()
        dbExecutor.awaitTermination(2, TimeUnit.SECONDS)
    }

    @Test
    fun backupPayload_exportAndRestore_remapsProjectIdsAndPreservesItems() = runBlocking {
        repository.ensureSeeded()
        val customProjectId = repository.createProject(CutProject(name = "Shop Cart", materialName = "3/4\" Ply"))
        repository.savePart(
            CutPart(projectId = customProjectId, label = "Cart Base", lengthMm = 900.0, widthMm = 450.0, quantity = 2),
        )
        repository.inventory.addOffcut(
            OffcutItem(
                label = "Walnut Drop",
                materialName = "Walnut Ply",
                lengthMm = 600.0,
                widthMm = 300.0,
                estimatedValue = 18.0,
            ),
        )
        repository.inventory.addLumberItem(
            LumberLineItem(
                label = "Apron Rail",
                species = "White Oak",
                thicknessQuarters = 6,
                widthMm = 101.6,
                lengthMm = 1828.8,
                quantity = 4,
                pricePerBoardFoot = 11.0,
            ),
        )

        val exported = repository.exportBackupPayload(nowMillis = 1_700_000_000_000L)
        val encodedJson = exporter.encodeBackupJson(exported)
        val decoded = exporter.decodeBackupJson(encodedJson)
        assertEquals(exported, decoded)

        val shiftedPayload = decoded.copy(
            projects = decoded.projects.map { it.copy(id = it.id + 1000L) },
            parts = decoded.parts.map { it.copy(projectId = it.projectId + 1000L) },
        )
        val firstRestoredId = repository.restoreBackupPayload(shiftedPayload)
        assertNotNull(firstRestoredId)

        val restoredProjects = repository.observeProjects().first()
        assertEquals(exported.projects.map { it.name }.toSet(), restoredProjects.map { it.name }.toSet())
        assertTrue(restoredProjects.any { it.id == firstRestoredId })

        val restoredCustom = restoredProjects.first { it.name == "Shop Cart" }
        assertNotEquals(customProjectId + 1000L, restoredCustom.id)
        val restoredCustomParts = repository.observeParts(restoredCustom.id).first()
        assertEquals(1, restoredCustomParts.size)
        assertEquals("Cart Base", restoredCustomParts.first().label)
        assertEquals(2, restoredCustomParts.first().quantity)

        val restoredOffcuts = repository.inventory.observeOffcuts().first()
        assertEquals(exported.offcuts.map { it.label }.toSet(), restoredOffcuts.map { it.label }.toSet())

        val restoredLumber = repository.inventory.observeLumberItems().first()
        assertEquals(exported.lumberItems.map { it.label }.toSet(), restoredLumber.map { it.label }.toSet())
    }

    @Test
    fun restoreBackupPayload_rejectsUnsupportedSchemaVersionWithoutWipingExistingData() = runBlocking {
        repository.ensureSeeded()
        repository.createProject(CutProject(name = "Keep Me", materialName = "Ply"))

        val invalidPayload =
            WorkshopBackupPayload(
                schemaVersion = 99,
                projects = listOf(CutProject(id = 1L, name = "Should Not Apply", materialName = "MDF")),
            )

        try {
            repository.restoreBackupPayload(invalidPayload)
            fail("Expected IllegalArgumentException for unsupported schemaVersion")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val projects = repository.observeProjects().first()
        assertTrue(projects.any { it.name == "Keep Me" })
    }

    @Test
    fun restoreBackupPayload_rejectsOrphanPartsWithoutWipingExistingData() = runBlocking {
        repository.ensureSeeded()
        repository.createProject(CutProject(name = "Existing Safe", materialName = "Ply"))

        val orphanPayload =
            WorkshopBackupPayload(
                schemaVersion = 1,
                projects = listOf(CutProject(id = 10L, name = "Valid Project", materialName = "Ply")),
                parts = listOf(CutPart(id = 1L, projectId = 999L, label = "Orphan", lengthMm = 300.0, widthMm = 200.0)),
            )

        try {
            repository.restoreBackupPayload(orphanPayload)
            fail("Expected IllegalArgumentException for orphan part projectId")
        } catch (_: IllegalArgumentException) {
            // Expected
        }

        val projects = repository.observeProjects().first()
        assertTrue(projects.any { it.name == "Existing Safe" })
    }

    @Test
    fun restoreBackupPayload_capsHugeQuantitiesAndSanitizesNegativeCosts() = runBlocking {
        val payload =
            WorkshopBackupPayload(
                schemaVersion = 1,
                projects =
                listOf(
                    CutProject(
                        id = 1L,
                        name = "Sanitized",
                        materialName = "Ply",
                        edgeBandingCostPerMeter = -5.0,
                        hardwareCost = -10.0,
                    ),
                ),
                parts =
                listOf(
                    CutPart(
                        id = 1L,
                        projectId = 1L,
                        label = "Massive",
                        lengthMm = 400.0,
                        widthMm = 200.0,
                        quantity = 2_000_000_000,
                    ),
                ),
            )

        val restoredId = repository.restoreBackupPayload(payload)
        assertNotNull(restoredId)
        val restoredProject = repository.observeProjects().first().first()
        assertEquals(0.0, restoredProject.edgeBandingCostPerMeter, 1e-6)
        assertEquals(0.0, restoredProject.hardwareCost, 1e-6)
        val restoredPart = repository.observeParts(restoredId!!).first().single()
        assertEquals(WorkshopRepository.MAX_ITEM_QUANTITY, restoredPart.quantity)
    }

    @Test
    fun restoreBackupPayload_rejectsOversizedTotalInstancesAndCorruptJson() = runBlocking {
        repository.ensureSeeded()
        val oversized =
            WorkshopBackupPayload(
                schemaVersion = 1,
                projects = listOf(CutProject(id = 1L, name = "Huge", materialName = "Ply")),
                parts =
                listOf(
                    CutPart(id = 1L, projectId = 1L, label = "A", lengthMm = 300.0, widthMm = 200.0, quantity = 500),
                    CutPart(id = 2L, projectId = 1L, label = "B", lengthMm = 300.0, widthMm = 200.0, quantity = 500),
                    CutPart(id = 3L, projectId = 1L, label = "C", lengthMm = 300.0, widthMm = 200.0, quantity = 1),
                ),
            )
        try {
            repository.restoreBackupPayload(oversized)
            fail("Expected IllegalArgumentException for exceeding MAX_TOTAL_INSTANCES")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
        try {
            exporter.decodeBackupJson("{not valid json")
            fail("Expected SerializationException for corrupt JSON")
        } catch (_: SerializationException) {
            // Expected
        }
    }

    @Test
    fun optimizer_capsInstancesAndSupportsCancellation() {
        val optimizer = GuillotineCutOptimizer()
        val project = CutProject(id = 1L, name = "Cap Test", materialName = "Ply")
        val hugeParts =
            (1..4).map { idx ->
                CutPart(
                    id = idx.toLong(),
                    projectId = 1L,
                    label = "P$idx",
                    lengthMm = 200.0,
                    widthMm = 200.0,
                    quantity = 500,
                )
            }
        val result = optimizer.optimize(project, hugeParts)
        val totalPlaced = result.sheets.sumOf { it.placedParts.size }
        assertTrue(
            "Expected placed <= ${GuillotineCutOptimizer.MAX_TOTAL_INSTANCES}",
            totalPlaced <= GuillotineCutOptimizer.MAX_TOTAL_INSTANCES,
        )
        assertEquals(listOf("P3", "P4"), result.unplacedParts.map { it.label })

        try {
            optimizer.optimize(project, hugeParts) { throw CancellationException("cancelled") }
            fail("Expected CancellationException")
        } catch (_: CancellationException) {
            // Expected
        }
    }

    @Test
    fun exporter_writesNonEmptyTxtCsvJsonAndPngFilesAndRejectsEmptyPdf() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val (project, parts) = WorkshopTemplates.starterBookshelfProject(1_700_000_000_000L)
        val plan = GuillotineCutOptimizer().optimize(project, parts)
        val unitImperial = io.appfactory.kerfcraft.domain.model.UnitSystem.IMPERIAL
        val unitMetric = io.appfactory.kerfcraft.domain.model.UnitSystem.METRIC
        val txt = exporter.exportTextFile(context, project, parts, plan, unitImperial)
        val csv = exporter.exportCsvFile(context, project, parts, unitMetric)
        val png = exporter.exportCutMapPng(context, project, plan.sheets.first(), unitImperial)
        val backup = WorkshopBackupPayload(1, 0L, listOf(project), parts)
        val jsonFile = exporter.exportBackupJsonFile(context, backup)
        assertTrue(txt.length() > 0 && csv.length() > 0 && png.length() > 0 && jsonFile.length() > 0)

        val emptyPlan = GuillotineCutOptimizer().optimize(project, emptyList())
        try {
            exporter.exportBlueprintPdf(context, project, emptyPlan, unitImperial)
            fail("Expected IllegalArgumentException for empty sheets")
        } catch (_: IllegalArgumentException) {
            // Expected
        }
    }

    @Test
    fun diskDatabaseCreateAndSeedWorks() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        context.deleteDatabase("kerf_craft.db")
        val diskDb = KerfCraftDatabase.create(context)
        try {
            val diskRepo = WorkshopRepository(diskDb.cutProjectDao(), diskDb.workshopInventoryDao())
            diskRepo.ensureSeeded()
            assertTrue(diskRepo.observeProjects().first().isNotEmpty())
        } finally {
            diskDb.close()
            context.deleteDatabase("kerf_craft.db")
        }
    }
}
