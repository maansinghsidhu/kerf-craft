package io.appfactory.kerfcraft.platform

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val manager = ReviewManagerFactory.create(activity)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (task.isSuccessful && !activity.isFinishing && !activity.isDestroyed) {
                manager.launchReviewFlow(activity, task.result)
            }
        }
    }
}
