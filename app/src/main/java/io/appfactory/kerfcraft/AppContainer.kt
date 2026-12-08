package io.appfactory.kerfcraft

import android.content.Context
import androidx.room.withTransaction
import io.appfactory.kerfcraft.data.export.CutListExporter
import io.appfactory.kerfcraft.data.local.KerfCraftDatabase
import io.appfactory.kerfcraft.data.preferences.WorkshopPreferencesRepository
import io.appfactory.kerfcraft.data.repository.WorkshopRepository
import io.appfactory.kerfcraft.domain.engine.GuillotineCutOptimizer
import io.appfactory.kerfcraft.platform.AccountAuthRepository
import io.appfactory.kerfcraft.platform.AiAdvisorRepository
import io.appfactory.kerfcraft.platform.EntitlementRepository
import io.appfactory.kerfcraft.platform.InAppReviewHelper
import io.appfactory.kerfcraft.platform.PlatformFactory

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: KerfCraftDatabase by lazy { KerfCraftDatabase.create(appContext) }
    val optimizer: GuillotineCutOptimizer by lazy { GuillotineCutOptimizer() }
    val repository: WorkshopRepository by lazy {
        WorkshopRepository(
            projectDao = database.cutProjectDao(),
            inventoryDao = database.workshopInventoryDao(),
            optimizer = optimizer,
            backupDao = database.workshopBackupDao(),
            runInTransaction = { block -> database.withTransaction { block() } },
        )
    }
    val preferencesRepository: WorkshopPreferencesRepository by lazy {
        WorkshopPreferencesRepository(appContext)
    }
    val entitlementRepository: EntitlementRepository by lazy {
        PlatformFactory.createEntitlementRepository(appContext)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        PlatformFactory.createAccountAuthRepository(appContext)
    }
    val aiAdvisorRepository: AiAdvisorRepository by lazy {
        PlatformFactory.createAiAdvisorRepository(appContext)
    }
    val inAppReviewHelper: InAppReviewHelper by lazy {
        PlatformFactory.createInAppReviewHelper()
    }
    val exporter: CutListExporter by lazy { CutListExporter() }
}
