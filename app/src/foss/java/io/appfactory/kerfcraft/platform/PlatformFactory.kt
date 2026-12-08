package io.appfactory.kerfcraft.platform

import android.content.Context

object PlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun createAiAdvisorRepository(context: Context): AiAdvisorRepository = PlatformAiAdvisorRepository(context)

    fun createEntitlementRepository(context: Context): EntitlementRepository =
        LocalPreviewEntitlementRepository(context)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
