package io.appfactory.kerfcraft

import android.app.Activity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.data.local.KerfCraftDatabase
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferencesRepository
import io.appfactory.kerfcraft.data.repository.WorkshopRepository
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.platform.AccountAuthRepository
import io.appfactory.kerfcraft.platform.AccountState
import io.appfactory.kerfcraft.platform.BillingPlanOption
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
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
        val user = AccountState.SignedIn(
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
        val user = AccountState.SignedIn(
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
        val user = AccountState.SignedIn("fake-signup-uid", name, savedEmail, "Email")
        _accountState.value = user
        return Result.success(user)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun syncBackup(payloadJson: String, itemCount: Int, preferences: Map<String, Any>): Result<Long> {
        savedBackupJson = payloadJson
        val now = System.currentTimeMillis()
        _syncState.value = CloudSyncState(CloudSyncStatus.SYNCED, now, "Synced $itemCount items")
        return Result.success(now)
    }

    override suspend fun restoreBackup(): Result<CloudRestoreData> = Result.success(CloudRestoreData(savedBackupJson))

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
    @get:Rule(order = 0)
    val tempFolder = TemporaryFolder()

    @get:Rule(order = 1)
    val composeRule = createComposeRule()

    private lateinit var database: KerfCraftDatabase
    private lateinit var dbExecutor: ExecutorService
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var repository: WorkshopRepository
    private lateinit var fakeAuth: FakeAccountAuthRepository
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: WorkshopViewModel

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        dbExecutor = Executors.newSingleThreadExecutor()
        database = Room
            .inMemoryDatabaseBuilder(context, KerfCraftDatabase::class.java)
            .setQueryExecutor(dbExecutor)
            .setTransactionExecutor(dbExecutor)
            .allowMainThreadQueries()
            .build()
        dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val prefsDataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { File(tempFolder.newFolder(), "workshop_prefs.preferences_pb") },
        )
        val entitlementDataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { File(tempFolder.newFolder(), "entitlements.preferences_pb") },
        )
        val optimizer = GuillotineCutOptimizer()
        repository = WorkshopRepository(
            projectDao = database.cutProjectDao(),
            inventoryDao = database.workshopInventoryDao(),
            optimizer = optimizer,
            backupDao = database.workshopBackupDao(),
        )
        fakeAuth = FakeAccountAuthRepository(supportsCloudAuth = true)
        val deps = WorkshopViewModelDeps(
            repository = repository,
            preferencesRepository = WorkshopPreferencesRepository(prefsDataStore),
            entitlementRepository = LocalPreviewEntitlementRepository(entitlementDataStore, dataStoreScope),
            accountAuthRepository = fakeAuth,
            aiAdvisorRepository = PlatformAiAdvisorRepository(context),
            optimizer = optimizer,
            exporter = CutListExporter(),
            appContext = null,
        )
        viewModelStore = ViewModelStore()
        val factory = viewModelFactory {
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
                viewModel.uiState.value.projects.size >= 2
        }
    }

    @Test
    fun authScreen_emailSignUpValidationAndSignIn_closesAuthAndShowsAccountInSettings() {
        launchAndAwaitSeed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("open_auth_button").performClick()
        composeRule.onNodeWithTag("auth_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("auth_email_input").performScrollTo().performTextInput("alex@workshop.com")
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("123")
        composeRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("auth_error_banner").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("auth_mode_signup").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("auth_name_input").fetchSemanticsNodes().isNotEmpty()
        }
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

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("logout_button"))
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

        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("delete_account_button"))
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
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("open_subscription_button"))
        composeRule.onNodeWithTag("open_subscription_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("subscription_screen").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToKey("comparison_table")
        composeRule.onNodeWithTag("plan_comparison_card").assertIsDisplayed()

        if (!DistributionInfo.IS_FOSS) {
            composeRule.onNode(hasScrollAction()).performScrollToKey("plan_cards")
            composeRule.onNodeWithTag("plan_card_monthly").assertIsDisplayed().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                viewModel.uiState.value.selectedBillingPlan == BillingPlanOption.MONTHLY
            }
            composeRule.onNodeWithTag("plan_card_lifetime").assertIsDisplayed().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                viewModel.uiState.value.selectedBillingPlan == BillingPlanOption.LIFETIME
            }
        } else {
            composeRule.onNodeWithTag("plan_card_lifetime").assertDoesNotExist()
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("subscription_upgrade_button"))
        composeRule.onNodeWithTag("subscription_upgrade_button").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) { viewModel.uiState.value.isPro }
        assertTrue(viewModel.uiState.value.isPro)

        if (!DistributionInfo.IS_FOSS) {
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("restore_purchases_button"))
            composeRule.onNodeWithTag("restore_purchases_button").assertIsDisplayed().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("restored", substring = true, ignoreCase = true)
                    .fetchSemanticsNodes()
                    .isNotEmpty() ||
                    viewModel.uiState.value.statusMessage == null
            }
            assertTrue(viewModel.uiState.value.isPro)
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("subscription_downgrade_button"))
        composeRule.onNodeWithTag("subscription_downgrade_button").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { !viewModel.uiState.value.isPro }
        assertFalse(viewModel.uiState.value.isPro)
    }

    @Test
    fun billingPlanOption_productIdsAndLocaleCommaDecimalsMatchPlaySpec() {
        assertEquals("kerfcraft_pro_monthly", BillingPlanOption.MONTHLY.id)
        assertEquals("kerfcraft_pro_yearly", BillingPlanOption.YEARLY.id)
        assertEquals("kerfcraft_pro_lifetime", BillingPlanOption.LIFETIME.id)
        assertTrue(BillingPlanOption.MONTHLY.isSubscription)
        assertTrue(BillingPlanOption.YEARLY.isSubscription)
        assertFalse(BillingPlanOption.LIFETIME.isSubscription)
        assertEquals(610.5, DimensionFormatter.parseToMm("610,5", UnitSystem.METRIC) ?: 0.0, 0.01)
    }
}
