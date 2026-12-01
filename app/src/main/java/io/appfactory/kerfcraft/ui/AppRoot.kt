package io.appfactory.kerfcraft.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.kerfcraft.data.preferences.ThemeMode
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.ui.screens.CutMapScreen
import io.appfactory.kerfcraft.ui.screens.LumberScreen
import io.appfactory.kerfcraft.ui.screens.LumberSubTab
import io.appfactory.kerfcraft.ui.screens.SettingsScreen
import io.appfactory.kerfcraft.ui.screens.ShopProScreen
import io.appfactory.kerfcraft.ui.theme.KerfCraftTheme

enum class KerfDestination(val label: String, val icon: ImageVector, val testTag: String) {
    CUT_MAP("Cut-Map", Icons.Outlined.DashboardCustomize, "nav_cutmap"),
    LUMBER("Lumber", Icons.Outlined.Straighten, "nav_lumber"),
    SHOP("Shop", Icons.Outlined.Build, "nav_shop"),
    SETTINGS("Settings", Icons.Outlined.Settings, "nav_settings"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(
    viewModel: WorkshopViewModel,
    initialDestination: KerfDestination = KerfDestination.CUT_MAP,
    initialLumberSubTab: LumberSubTab = LumberSubTab.BOARD_FOOT,
    triggerNewProjectOnLaunch: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentDestination by rememberSaveable { mutableStateOf(initialDestination) }
    var pendingNewProject by rememberSaveable { mutableStateOf(triggerNewProjectOnLaunch) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val darkTheme =
        when (state.preferences.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

    KerfCraftTheme(darkTheme = darkTheme, dynamicColor = state.preferences.dynamicColor) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "KerfCraft",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                            )
                            if (state.isPro) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    },
                    colors =
                    TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    KerfDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentDestination == dest,
                            onClick = { currentDestination = dest },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag(dest.testTag),
                        )
                    }
                }
            },
        ) { innerPadding ->
            val contentModifier = Modifier.padding(innerPadding)
            when (currentDestination) {
                KerfDestination.CUT_MAP ->
                    CutMapScreen(
                        state = state,
                        openNewProjectOnLaunch = pendingNewProject,
                        onConsumedNewProjectTrigger = { pendingNewProject = false },
                        onSelectProject = viewModel::selectProject,
                        onCreateProject = viewModel::createProject,
                        onApplyPreset = viewModel::applyStockPreset,
                        onSavePart = viewModel::savePart,
                        onDeletePart = viewModel::deletePart,
                        onSelectSheet = viewModel::selectSheet,
                        onSelectPlacedPart = viewModel::selectPlacedPart,
                        onDismissOnboarding = viewModel::dismissOnboarding,
                        onExportText = { viewModel.exportCutListText(context) },
                        onExportCsv = { viewModel.exportCutListCsv(context) },
                        onExportPdf = { viewModel.exportBlueprintPdf(context) },
                        onExportPng = { viewModel.exportSheetPng(context) },
                        modifier = contentModifier,
                    )
                KerfDestination.LUMBER ->
                    LumberScreen(
                        state = state,
                        initialSubTab = initialLumberSubTab,
                        onAddLumberItem = viewModel::addLumberItem,
                        onDeleteLumberItem = viewModel::deleteLumberItem,
                        modifier = contentModifier,
                    )
                KerfDestination.SHOP ->
                    ShopProScreen(
                        state = state,
                        onUnlockProPreview = { viewModel.setPreviewTier(AppTier.PRO) },
                        onToggleStepDone = viewModel::toggleCutStepCompleted,
                        onToggleUseOffcutsFirst = viewModel::setUseOffcutsFirst,
                        onAddOffcut = viewModel::addOffcut,
                        onSaveReusableDrop = viewModel::saveReusableDropAsOffcut,
                        onDeleteOffcut = viewModel::deleteOffcut,
                        onRunAiAdvisor = viewModel::runAiAdvisor,
                        modifier = contentModifier,
                    )
                KerfDestination.SETTINGS ->
                    SettingsScreen(
                        state = state,
                        onSetUnitSystem = viewModel::setUnitSystem,
                        onSetKerfMm = viewModel::setDefaultKerfMm,
                        onSetEdgeTrimMm = viewModel::setDefaultEdgeTrimMm,
                        onSetDefaultGrain = viewModel::setDefaultGrainLock,
                        onSetPreviewTier = viewModel::setPreviewTier,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetDynamicColor = viewModel::setDynamicColor,
                        onSignIn = viewModel::signIn,
                        onSignOut = viewModel::signOut,
                        modifier = contentModifier,
                    )
            }
        }
    }
}
