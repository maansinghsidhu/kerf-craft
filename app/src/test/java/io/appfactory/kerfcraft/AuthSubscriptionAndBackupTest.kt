package io.appfactory.kerfcraft

import android.app.Activity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.data.local.KerfCraftDatabase
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferencesRepository
import io.appfactory.kerfcraft.data.repository.WorkshopRepository
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.LumberLineItem
import io.appfactory.kerfcraft.domain.model.OffcutItem
import io.appfactory.kerfcraft.platform.AccountAuthRepository
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.CloudRestoreData
import io.appfactory.kerfcraft.platform.CloudSyncState
import io.appfactory.kerfcraft.platform.CloudSyncStatus
import io.appfactory.kerfcraft.platform.DeleteAccountResult
import io.appfactory.kerfcraft.platform.DistributionInfo
import io.appfactory.kerfcraft.platform.LocalPreviewEntitlementRepository
import io.appfactory.kerfcraft.platform.PlatformAiAdvisorRepository
import io.appfactory.kerfcraft.ui.AppRoot
import io.appfactory.kerfcraft.ui.WorkshopViewModel
import io.appfactory.kerfcraft.ui.WorkshopViewModelDeps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

private class FakeAccountAuthRepository(
    override val supportsCloudAuth: Boolean = true,
    override val isFirebaseConfigured: Boolean = true,
    var requireReauth: Boolean = false,
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    var cloudDataDeletedCount: Int = 0
    var authUserDeletedCount: Int = 0
    var reauthAttempts: Int = 0
    private var savedEmail: String = "carpenter@kerfcraft.app"
    private var savedBackupJson: String? = null

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val user =
            AccountState.SignedIn(
                uid = "fake-google-uid",
                displayName = "Google Carpenter",
                email = savedEmail,
                provider = "Google",
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        savedEmail = email.trim()
        val user =
            AccountState.SignedIn(
                uid = "fake-email-uid",
                displayName = savedEmail.substringBefore("@"),
                email = savedEmail,
                provider = "Email",
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        savedEmail = email.trim()
        val name = displayName.trim().ifBlank { savedEmail.substringBefore("@") }
        val user =
            AccountState.SignedIn(
                uid = "fake-signup-uid",
                displayName = name,
                email = savedEmail,
                provider = "Email",
            )
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun syncBackup(
        payloadJson: String,
        itemCount: Int,
        preferences: Map<String, Any>,
    ): Result<Long> {
        savedBackupJson = payloadJson
        val now = System.currentTimeMillis()
        _syncState.value = CloudSyncState(CloudSyncStatus.SYNCED, now, "Synced $itemCount items")
        return Result.success(now)
    }

    override suspend fun restoreBackup(): Result<CloudRestoreData> =
        Result.success(CloudRestoreData(savedBackupJson))

    override suspend fun deleteAccount(reauthPassword: String?, activity: Activity?): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        if (reauthPassword != null) reauthAttempts++
        return when {
            current == null -> DeleteAccountResult.Failure("No signed-in account.")
            requireReauth && reauthPassword != "secret123" ->
                DeleteAccountResult.RequiresRecentLogin(requiresPassword = true, email = current.email)
            else -> {
                cloudDataDeletedCount++
                savedBackupJson = null
                authUserDeletedCount++
                _accountState.value = AccountState.SignedOut
                _syncState.value = CloudSyncState()
                DeleteAccountResult.Success
            }
        }
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
        _syncState.value = CloudSyncState()
    }
}

@RunWith(RobolectricTestRunner::class)
class AuthSubscriptionAndBackupTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var database: KerfCraftDatabase
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var repository: WorkshopRepository
    private lateinit var exporter: CutListExporter
    private lateinit var fakeAuth: FakeAccountAuthRepository
    private lateinit var viewModel: WorkshopViewModel

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        database =
            Room
                .inMemoryDatabaseBuilder(context, KerfCraftDatabase::class.java)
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
        repository =
            WorkshopRepository(
                projectDao = database.cutProjectDao(),
                inventoryDao = database.workshopInventoryDao(),
                optimizer = optimizer,
                backupDao = database.workshopBackupDao(),
            )
        exporter = CutListExporter()
        fakeAuth = FakeAccountAuthRepository(supportsCloudAuth = true)
        viewModel =
            WorkshopViewModel(
                WorkshopViewModelDeps(
                    repository = repository,
                    preferencesRepository = WorkshopPreferencesRepository(prefsDataStore),
                    entitlementRepository = LocalPreviewEntitlementRepository(entitlementDataStore, dataStoreScope),
                    accountAuthRepository = fakeAuth,
                    aiAdvisorRepository = PlatformAiAdvisorRepository(context),
                    optimizer = optimizer,
                    exporter = exporter,
                    appContext = null,
                ),
            )
    }

    @After
    fun tearDown() {
        dataStoreScope.cancel()
        database.close()
    }

    private fun launchAndAwaitSeed() {
        composeRule.setContent {
            AppRoot(viewModel = viewModel)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("kpi_sheets").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun authScreen_emailSignUpValidationAndSignIn_closesAuthAndShowsAccountInSettings() {
        launchAndAwaitSeed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("open_auth_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("auth_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("auth_email_input").performScrollTo().performTextInput("alex@workshop.com")
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("123")
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("auth_mode_signup").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_name_input").performScrollTo().performTextInput("Alex Carpenter")
        composeRule.onNodeWithTag("auth_email_input").performScrollTo().performTextReplacement("alex@workshop.com")
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().performTextReplacement("secret123")
        composeRule.onNodeWithTag("auth_confirm_password_input").performScrollTo().performTextInput("secret123")
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Alex Carpenter").assertIsDisplayed()
        composeRule.onNodeWithTag("logout_button").assertIsDisplayed()
        composeRule.onNodeWithTag("delete_account_button").assertIsDisplayed()
    }

    @Test
    fun logoutFlow_confirmationDialog_signsOutAndPreservesLocalProjects() {
        launchAndAwaitSeed()
        val projectsBefore = viewModel.uiState.value.projects.map { it.name }
        assertTrue(projectsBefore.isNotEmpty())

        runBlocking { fakeAuth.signInWithEmail("alex@workshop.com", "secret123") }
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("logout_button").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("logout_button").performClick()
        composeRule.onNodeWithTag("confirm_logout_button").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("open_auth_button").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(AccountState.SignedOut, fakeAuth.accountState.value)
        assertEquals(projectsBefore, viewModel.uiState.value.projects.map { it.name })
    }

    @Test
    fun deleteAccountFlow_requiresRecentLogin_promptsReauthBeforeDeletingCloudData() {
        fakeAuth.requireReauth = true
        launchAndAwaitSeed()
        runBlocking { fakeAuth.signInWithEmail("alex@workshop.com", "secret123") }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("delete_account_button").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("delete_account_button").performClick()
        composeRule.onNodeWithTag("delete_account_step1_continue").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("delete_confirm_input").assertIsDisplayed().performTextInput("DELETE")
        composeRule.onNodeWithTag("delete_account_step2_confirm").assertIsEnabled().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("reauth_password_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reauth_password_input").assertIsDisplayed()
        assertEquals(0, fakeAuth.cloudDataDeletedCount)
        assertEquals(0, fakeAuth.authUserDeletedCount)

        composeRule.onNodeWithTag("reauth_password_input").performTextInput("secret123")
        composeRule.onNodeWithTag("reauth_confirm_delete_button").assertIsEnabled().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("open_auth_button").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, fakeAuth.reauthAttempts)
        assertEquals(1, fakeAuth.cloudDataDeletedCount)
        assertEquals(1, fakeAuth.authUserDeletedCount)
        assertEquals(AccountState.SignedOut, fakeAuth.accountState.value)
    }

    @Test
    fun subscriptionScreen_selectPlanUpgradeAndRestore_updatesTier() {
        launchAndAwaitSeed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("open_subscription_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("subscription_screen").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToKey("comparison_table")
        composeRule.onNodeWithTag("plan_comparison_card").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToKey("plan_cards")
        composeRule.onNodeWithTag("plan_card_lifetime").assertIsDisplayed().performClick()

        composeRule.onNode(hasScrollAction()).performScrollToKey("upgrade_cta")
        composeRule.onNodeWithTag("subscription_upgrade_button").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) { viewModel.uiState.value.isPro }
        assertTrue(viewModel.uiState.value.isPro)

        composeRule.onNode(hasScrollAction()).performScrollToKey("upgrade_cta")
        if (!DistributionInfo.IS_FOSS) {
            composeRule.onNodeWithTag("restore_purchases_button").assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            assertTrue(viewModel.uiState.value.isPro)
        }

        composeRule.onNodeWithTag("subscription_downgrade_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { !viewModel.uiState.value.isPro }
        assertFalse(viewModel.uiState.value.isPro)
    }

    @Test
    fun backupPayload_exportAndRestore_remapsProjectIdsAndPreservesItems() = runBlocking {
        repository.ensureSeeded()
        val customProjectId =
            repository.createProject(CutProject(name = "Shop Cart", materialName = "3/4\" Ply"))
        repository.savePart(
            CutPart(
                projectId = customProjectId,
                label = "Cart Base",
                lengthMm = 900.0,
                widthMm = 450.0,
                quantity = 2,
            ),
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

        val shiftedPayload =
            decoded.copy(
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
}
