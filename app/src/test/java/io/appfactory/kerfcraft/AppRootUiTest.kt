package io.appfactory.kerfcraft

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.data.local.KerfCraftDatabase
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferencesRepository
import io.appfactory.kerfcraft.data.repository.WorkshopRepository
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.engine.WorkshopTemplates
import io.appfactory.kerfcraft.platform.LocalPreviewEntitlementRepository
import io.appfactory.kerfcraft.platform.PlatformAccountAuthRepository
import io.appfactory.kerfcraft.platform.PlatformAiAdvisorRepository
import io.appfactory.kerfcraft.ui.AppRoot
import io.appfactory.kerfcraft.ui.WorkshopAction
import io.appfactory.kerfcraft.ui.WorkshopViewModel
import io.appfactory.kerfcraft.ui.WorkshopViewModelDeps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule(order = 0)
    val tempFolder = TemporaryFolder()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private lateinit var database: KerfCraftDatabase
    private lateinit var dbExecutor: ExecutorService
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var deps: WorkshopViewModelDeps
    private lateinit var viewModel: WorkshopViewModel

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        dbExecutor = Executors.newSingleThreadExecutor()
        database =
            Room
                .inMemoryDatabaseBuilder(context, KerfCraftDatabase::class.java)
                .setQueryExecutor(dbExecutor)
                .setTransactionExecutor(dbExecutor)
                .allowMainThreadQueries()
                .build()
        dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val prefsDataStore =
            PreferenceDataStoreFactory.create(
                scope = dataStoreScope,
                produceFile = { File(tempFolder.newFolder(), "workshop_prefs.preferences_pb") },
            )
        val entitlementDataStore =
            PreferenceDataStoreFactory.create(
                scope = dataStoreScope,
                produceFile = { File(tempFolder.newFolder(), "entitlements.preferences_pb") },
            )
        val optimizer = GuillotineCutOptimizer()
        deps =
            WorkshopViewModelDeps(
                repository =
                WorkshopRepository(
                    projectDao = database.cutProjectDao(),
                    inventoryDao = database.workshopInventoryDao(),
                    optimizer = optimizer,
                ),
                preferencesRepository = WorkshopPreferencesRepository(prefsDataStore),
                entitlementRepository = LocalPreviewEntitlementRepository(entitlementDataStore, dataStoreScope),
                accountAuthRepository = PlatformAccountAuthRepository(context),
                aiAdvisorRepository = PlatformAiAdvisorRepository(context),
                optimizer = optimizer,
                exporter = CutListExporter(),
                appContext = null,
            )
        viewModelStore = ViewModelStore()
        val factory =
            viewModelFactory {
                initializer { WorkshopViewModel(deps) }
            }
        viewModel = ViewModelProvider(viewModelStore, factory)[WorkshopViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        runBlocking { dataStoreScope.coroutineContext.job.cancelAndJoin() }
        dbExecutor.shutdownNow()
        dbExecutor.awaitTermination(2, TimeUnit.SECONDS)
        database.close()
    }

    private fun launchAndAwaitSeed() {
        composeRule.setContent {
            AppRoot(viewModel = viewModel)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("kpi_sheets").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.projects.size >= 2 &&
                viewModel.uiState.value.parts.size >= 4
        }
    }

    @Test
    fun appLaunch_rendersTitleKpiTilesAndBottomNav() {
        launchAndAwaitSeed()

        composeRule.onNodeWithText("KerfCraft").assertIsDisplayed()
        composeRule.onNodeWithTag("kpi_sheets").assertIsDisplayed()
        composeRule.onNodeWithTag("kpi_yield").assertIsDisplayed()
        composeRule.onNodeWithTag("kpi_waste").assertIsDisplayed()
        composeRule.onNodeWithTag("kpi_kerf").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_cutmap").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_lumber").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_shop").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()
    }

    @Test
    fun navigateToLumber_rendersBoardFootCalculator() {
        launchAndAwaitSeed()

        composeRule.onNodeWithTag("nav_lumber").performClick()
        composeRule.onNodeWithTag("lumber_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("board_foot_totals_card").assertIsDisplayed()
        composeRule.onNodeWithText("Board-Foot Calculator").assertIsDisplayed()
    }

    @Test
    fun toggleProPreviewInSettings_unlocksShopCutStepsAndAiAdvisor() {
        launchAndAwaitSeed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen").performScrollToKey("developer_preview_card")
        composeRule.onNodeWithTag("developer_tools_toggle").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("tier_pro_switch").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("tier_pro_switch"))
        composeRule.onNodeWithTag("tier_pro_switch").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("PRO").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tier_pro_switch").assertIsOn()

        composeRule.onNodeWithTag("nav_shop").performClick()
        composeRule.onNodeWithTag("shop_pro_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pro_gate_card").assertDoesNotExist()
        composeRule.onNodeWithTag("cut_sequence_header").assertIsDisplayed()
        composeRule
            .onNodeWithTag("cut_step_S1-C1")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOff()
            .performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("1 / ", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("cut_step_S1-C1").assertIsOn()

        composeRule.onNodeWithTag("shop_subtab_advisor").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("run_ai_advisor_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("run_ai_advisor_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("Offline", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("shop_pro_screen").performScrollToIndex(2)
        composeRule.onAllNodesWithTag("advisor_rec_card").onFirst().assertIsDisplayed()
    }

    @Test
    fun cutMap_addEditAndDeletePart_updatesPartsListAndPlan() {
        launchAndAwaitSeed()

        val initialCount = viewModel.uiState.value.parts.size
        composeRule.onNodeWithTag("cutmap_screen").performScrollToNode(hasTestTag("add_part_button"))
        composeRule.onNodeWithTag("add_part_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("part_label_input").assertIsDisplayed().performTextReplacement("Test Cleat")
        composeRule.onNodeWithTag("part_save_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("part_save_button").fetchSemanticsNodes().isEmpty()
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.waitForIdle()
            viewModel.uiState.value.parts.size == initialCount + 1 &&
                viewModel.uiState.value.parts.any { it.label == "Test Cleat" }
        }
        val addedPart = viewModel.uiState.value.parts.first { it.label == "Test Cleat" }
        composeRule.onNodeWithTag("cutmap_screen").performScrollToNode(hasTestTag("edit_part_${addedPart.id}"))
        composeRule.onNodeWithTag("edit_part_${addedPart.id}").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("part_label_input").assertIsDisplayed().performTextReplacement("Updated Cleat")
        composeRule.onNodeWithTag("part_save_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("part_save_button").fetchSemanticsNodes().isEmpty()
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.waitForIdle()
            viewModel.uiState.value.parts.any { it.id == addedPart.id && it.label == "Updated Cleat" }
        }
        composeRule.onNodeWithTag("cutmap_screen").performScrollToNode(hasTestTag("delete_part_${addedPart.id}"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("delete_part_${addedPart.id}").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("delete_part_${addedPart.id}").fetchSemanticsNodes().isEmpty() &&
                viewModel.uiState.value.parts.size == initialCount &&
                viewModel.uiState.value.parts.none { it.id == addedPart.id }
        }
    }

    @Test
    fun savedStateRestoresOverridesAndRapidMutationsDoNotOverwrite() {
        val restoredStore = ViewModelStore()
        val restored =
            ViewModelProvider(
                restoredStore,
                viewModelFactory {
                    initializer {
                        WorkshopViewModel(
                            deps = deps,
                            savedStateHandle =
                            SavedStateHandle(
                                mapOf(
                                    "selected_sheet_index" to 1,
                                    "editing_part_id" to 7L,
                                    "auth_success_tick" to 4,
                                    "pending_reauth_email" to "shop@kerfcraft.app",
                                    "pending_reauth_needs_pwd" to true,
                                ),
                            ),
                        )
                    }
                },
            )[WorkshopViewModel::class.java]
        assertEquals(1, restored.uiState.value.selectedSheetIndex)
        assertEquals(7L, restored.uiState.value.editingPartId)
        assertEquals(4, restored.uiState.value.authSuccessTick)
        assertEquals("shop@kerfcraft.app", restored.uiState.value.pendingReauthForDelete?.email)
        assertEquals(true, restored.uiState.value.pendingReauthForDelete?.requiresPassword)
        restoredStore.clear()

        launchAndAwaitSeed()
        val preset = WorkshopTemplates.standardSheets.last()
        viewModel.onAction(WorkshopAction.SetKerfMm(4.0))
        viewModel.onAction(WorkshopAction.ApplyStockPreset(preset))
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.waitForIdle()
            val proj = viewModel.uiState.value.activeProject
            proj != null && proj.kerfMm == 4.0 && proj.materialName == preset.name
        }

        composeRule.onNodeWithTag("cutmap_screen").performScrollToNode(hasTestTag("canvas_zoom_in"))
        composeRule.onNodeWithTag("canvas_zoom_in").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("canvas_zoom_reset").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_lumber").performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithTag("lumber_subtab_fractions")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lumber_screen").performScrollToKey("fraction_converter")
        composeRule.onNodeWithTag("fraction_converter_card").assertIsDisplayed()
        composeRule.onNodeWithTag("lumber_screen").performScrollToNode(hasTestTag("fraction_quick_3_8"))
        composeRule.onNodeWithTag("fraction_quick_3_8").assertIsDisplayed().performClick()
    }

    @Test
    fun lumberSubTab_survivesBottomNavSwitchWithLaunchEventId() {
        composeRule.setContent {
            AppRoot(viewModel = viewModel, launchEventId = 1)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("kpi_sheets").fetchSemanticsNodes().isNotEmpty() &&
                viewModel.uiState.value.projects.size >= 2
        }

        composeRule.onNodeWithTag("nav_lumber").performClick()
        composeRule.waitForIdle()
        composeRule
            .onNodeWithTag("lumber_subtab_fractions")
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lumber_screen").performScrollToKey("fraction_converter")
        composeRule.onNodeWithTag("fraction_converter_card").assertIsDisplayed()

        // Switch away to Cut-Map and back to Lumber while launchEventId == 1 remains active
        composeRule.onNodeWithTag("nav_cutmap").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_lumber").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lumber_screen").performScrollToKey("fraction_converter")
        composeRule.onNodeWithTag("fraction_converter_card").assertIsDisplayed()
    }
}
