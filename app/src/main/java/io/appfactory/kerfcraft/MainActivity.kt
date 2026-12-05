package io.appfactory.kerfcraft

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.kerfcraft.platform.AppLocaleManager
import io.appfactory.kerfcraft.ui.AppRoot
import io.appfactory.kerfcraft.ui.KerfDestination
import io.appfactory.kerfcraft.ui.LumberSubTab
import io.appfactory.kerfcraft.ui.WorkshopViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WorkshopViewModel by viewModels {
        val app = application as KerfCraftApplication
        WorkshopViewModel.factory(app.container, applicationContext)
    }

    private var launchRoute by mutableStateOf(LaunchRoute())
    private var launchEventId by mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            launchRoute = parseLaunchRoute(intent)
            launchEventId = 1
        } else {
            launchRoute =
                LaunchRoute(
                    destination =
                    savedInstanceState
                        .getString(KEY_LAUNCH_DESTINATION)
                        ?.let { name -> runCatching { KerfDestination.valueOf(name) }.getOrNull() }
                        ?: KerfDestination.CUT_MAP,
                    lumberSubTab =
                    savedInstanceState
                        .getString(KEY_LAUNCH_LUMBER_SUB_TAB)
                        ?.let { name -> runCatching { LumberSubTab.valueOf(name) }.getOrNull() }
                        ?: LumberSubTab.BOARD_FOOT,
                    openNewProject = savedInstanceState.getBoolean(KEY_LAUNCH_OPEN_NEW_PROJECT, false),
                )
            launchEventId = savedInstanceState.getInt(KEY_LAUNCH_EVENT_ID, 0)
        }
        setContent {
            AppRoot(
                viewModel = viewModel,
                initialDestination = launchRoute.destination,
                initialLumberSubTab = launchRoute.lumberSubTab,
                triggerNewProjectOnLaunch = launchRoute.openNewProject,
                launchEventId = launchEventId,
                onResolvedDarkTheme = { isDark ->
                    val style =
                        if (isDark) {
                            SystemBarStyle.dark(Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                },
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_LAUNCH_DESTINATION, launchRoute.destination.name)
        outState.putString(KEY_LAUNCH_LUMBER_SUB_TAB, launchRoute.lumberSubTab.name)
        outState.putBoolean(KEY_LAUNCH_OPEN_NEW_PROJECT, launchRoute.openNewProject)
        outState.putInt(KEY_LAUNCH_EVENT_ID, launchEventId)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchRoute = parseLaunchRoute(intent)
        launchEventId++
    }

    private data class LaunchRoute(
        val destination: KerfDestination = KerfDestination.CUT_MAP,
        val lumberSubTab: LumberSubTab = LumberSubTab.BOARD_FOOT,
        val openNewProject: Boolean = false,
    )

    private fun parseLaunchRoute(intent: Intent?): LaunchRoute = when (intent?.action) {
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
        private const val KEY_LAUNCH_DESTINATION = "launch_destination"
        private const val KEY_LAUNCH_LUMBER_SUB_TAB = "launch_lumber_sub_tab"
        private const val KEY_LAUNCH_OPEN_NEW_PROJECT = "launch_open_new_project"
        private const val KEY_LAUNCH_EVENT_ID = "launch_event_id"
    }
}
