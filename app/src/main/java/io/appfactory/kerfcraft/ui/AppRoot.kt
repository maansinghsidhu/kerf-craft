package io.appfactory.kerfcraft.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.kerfcraft.data.preferences.ThemeMode
import io.appfactory.kerfcraft.platform.AppTier
import io.appfactory.kerfcraft.ui.screens.CutMapScreen
import io.appfactory.kerfcraft.ui.screens.LumberScreen
import io.appfactory.kerfcraft.ui.screens.SettingsScreen
import io.appfactory.kerfcraft.ui.screens.ShopProScreen
import io.appfactory.kerfcraft.ui.theme.KerfCraftTheme

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    viewModel: WorkshopViewModel,
    initialDestination: KerfDestination = KerfDestination.CUT_MAP,
    initialLumberSubTab: LumberSubTab = LumberSubTab.BOARD_FOOT,
    triggerNewProjectOnLaunch: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestination by rememberSaveable { mutableStateOf(initialDestination) }
    var pendingNewProject by rememberSaveable { mutableStateOf(triggerNewProjectOnLaunch) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onAction(WorkshopAction.ClearStatusMessage)
    }

    val darkTheme =
        when (state.preferences.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }

    KerfCraftTheme(darkTheme = darkTheme, dynamicColor = state.preferences.dynamicColor) {
        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = { KerfCraftTopBar(isPro = state.isPro) },
            bottomBar = {
                KerfCraftBottomBar(
                    current = currentDestination,
                    onSelect = { currentDestination = it },
                )
            },
        ) { innerPadding ->
            AppDestinationHost(
                destination = currentDestination,
                state = state,
                initialLumberSubTab = initialLumberSubTab,
                pendingNewProject = pendingNewProject,
                onConsumedNewProject = { pendingNewProject = false },
                onAction = viewModel::onAction,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KerfCraftTopBar(isPro: Boolean) {
    CenterAlignedTopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "KerfCraft", style = MaterialTheme.typography.titleLarge, maxLines = 1)
                if (isPro) {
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
}

@Composable
private fun KerfCraftBottomBar(current: KerfDestination, onSelect: (KerfDestination) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        KerfDestination.entries.forEach { dest ->
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(dest.icon, contentDescription = dest.label) },
                label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(dest.testTag),
            )
        }
    }
}

@Composable
private fun AppDestinationHost(
    destination: KerfDestination,
    state: WorkshopUiState,
    initialLumberSubTab: LumberSubTab,
    pendingNewProject: Boolean,
    onConsumedNewProject: () -> Unit,
    onAction: (WorkshopAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when (destination) {
        KerfDestination.CUT_MAP ->
            CutMapScreen(
                state = state,
                openNewProjectOnLaunch = pendingNewProject,
                onConsumedNewProjectTrigger = onConsumedNewProject,
                onSelectProject = { onAction(WorkshopAction.SelectProject(it)) },
                onCreateProject = { name, preset -> onAction(WorkshopAction.CreateProject(name, preset)) },
                onApplyPreset = { onAction(WorkshopAction.ApplyStockPreset(it)) },
                onSavePart = { onAction(WorkshopAction.SavePart(it)) },
                onDeletePart = { onAction(WorkshopAction.DeletePart(it)) },
                onSelectSheet = { onAction(WorkshopAction.SelectSheet(it)) },
                onSelectPlacedPart = { onAction(WorkshopAction.SelectPlacedPart(it)) },
                onDismissOnboarding = { onAction(WorkshopAction.DismissOnboarding) },
                onExportText = { onAction(WorkshopAction.ExportText(context)) },
                onExportCsv = { onAction(WorkshopAction.ExportCsv(context)) },
                onExportPdf = { onAction(WorkshopAction.ExportPdf(context)) },
                onExportPng = { onAction(WorkshopAction.ExportPng(context)) },
                modifier = modifier,
            )
        KerfDestination.LUMBER ->
            LumberScreen(
                state = state,
                initialSubTab = initialLumberSubTab,
                onAddLumberItem = { onAction(WorkshopAction.AddLumberItem(it)) },
                onDeleteLumberItem = { onAction(WorkshopAction.DeleteLumberItem(it)) },
                modifier = modifier,
            )
        KerfDestination.SHOP ->
            ShopProScreen(
                state = state,
                onUnlockProPreview = { onAction(WorkshopAction.SetPreviewTier(AppTier.PRO)) },
                onToggleStepDone = { onAction(WorkshopAction.ToggleCutStep(it)) },
                onToggleUseOffcutsFirst = { onAction(WorkshopAction.SetUseOffcutsFirst(it)) },
                onAddOffcut = { onAction(WorkshopAction.AddOffcut(it)) },
                onSaveReusableDrop = { rect, sheetIdx -> onAction(WorkshopAction.SaveReusableDrop(rect, sheetIdx)) },
                onDeleteOffcut = { onAction(WorkshopAction.DeleteOffcut(it)) },
                onRunAiAdvisor = { onAction(WorkshopAction.RunAiAdvisor) },
                modifier = modifier,
            )
        KerfDestination.SETTINGS ->
            SettingsScreen(
                state = state,
                onSetUnitSystem = { onAction(WorkshopAction.SetUnitSystem(it)) },
                onSetKerfMm = { onAction(WorkshopAction.SetKerfMm(it)) },
                onSetEdgeTrimMm = { onAction(WorkshopAction.SetEdgeTrimMm(it)) },
                onSetDefaultGrain = { onAction(WorkshopAction.SetDefaultGrain(it)) },
                onSetPreviewTier = { onAction(WorkshopAction.SetPreviewTier(it)) },
                onSetThemeMode = { onAction(WorkshopAction.SetThemeMode(it)) },
                onSetDynamicColor = { onAction(WorkshopAction.SetDynamicColor(it)) },
                onSignIn = { onAction(WorkshopAction.SignIn(it)) },
                onSignOut = { onAction(WorkshopAction.SignOut) },
                modifier = modifier,
            )
    }
}
