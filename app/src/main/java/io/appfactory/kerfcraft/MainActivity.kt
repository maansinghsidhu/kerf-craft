package io.appfactory.kerfcraft

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.appfactory.kerfcraft.ui.AppRoot
import io.appfactory.kerfcraft.ui.KerfDestination
import io.appfactory.kerfcraft.ui.LumberSubTab
import io.appfactory.kerfcraft.ui.WorkshopViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WorkshopViewModel by viewModels {
        val app = application as KerfCraftApplication
        WorkshopViewModel.factory(app.container, applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val route = parseLaunchRoute(intent)
        setContent {
            AppRoot(
                viewModel = viewModel,
                initialDestination = route.destination,
                initialLumberSubTab = route.lumberSubTab,
                triggerNewProjectOnLaunch = route.openNewProject,
            )
        }
    }

    private data class LaunchRoute(
        val destination: KerfDestination = KerfDestination.CUT_MAP,
        val lumberSubTab: LumberSubTab = LumberSubTab.BOARD_FOOT,
        val openNewProject: Boolean = false,
    )

    private fun parseLaunchRoute(intent: Intent?): LaunchRoute =
        when (intent?.action) {
            ACTION_NEW_PROJECT -> LaunchRoute(destination = KerfDestination.CUT_MAP, openNewProject = true)
            ACTION_BOARD_FOOT ->
                LaunchRoute(destination = KerfDestination.LUMBER, lumberSubTab = LumberSubTab.BOARD_FOOT)
            ACTION_FRACTION_CONVERTER ->
                LaunchRoute(destination = KerfDestination.LUMBER, lumberSubTab = LumberSubTab.FRACTIONS)
            else -> LaunchRoute()
        }

    companion object {
        const val ACTION_OPEN_CUTMAP = "io.appfactory.kerfcraft.action.OPEN_CUTMAP"
        const val ACTION_NEW_PROJECT = "io.appfactory.kerfcraft.action.NEW_PROJECT"
        const val ACTION_BOARD_FOOT = "io.appfactory.kerfcraft.action.BOARD_FOOT"
        const val ACTION_FRACTION_CONVERTER = "io.appfactory.kerfcraft.action.FRACTION_CONVERTER"
    }
}
