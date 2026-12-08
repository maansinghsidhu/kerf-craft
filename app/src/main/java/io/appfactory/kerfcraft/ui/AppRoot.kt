package io.appfactory.kerfcraft.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.data.preferences.ThemeMode
import io.appfactory.kerfcraft.ui.screens.AuthScreen
import io.appfactory.kerfcraft.ui.screens.CutMapScreen
import io.appfactory.kerfcraft.ui.screens.LumberScreen
import io.appfactory.kerfcraft.ui.screens.SettingsScreen
import io.appfactory.kerfcraft.ui.screens.ShopProScreen
import io.appfactory.kerfcraft.ui.screens.SubscriptionScreen
import io.appfactory.kerfcraft.ui.theme.KerfCraftTheme
import android.graphics.Color as AndroidColor

@Composable
fun AppRoot(
    viewModel: WorkshopViewModel,
    initialDestination: KerfDestination = KerfDestination.CUT_MAP,
    initialLumberSubTab: LumberSubTab = LumberSubTab.BOARD_FOOT,
    triggerNewProjectOnLaunch: Boolean = false,
    launchEventId: Int = 0,
    onResolvedDarkTheme: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestination by rememberSaveable { mutableStateOf(initialDestination) }
    var activeModal by rememberSaveable { mutableStateOf(WorkshopModalRoute.NONE) }
    var pendingNewProject by rememberSaveable { mutableStateOf(triggerNewProjectOnLaunch) }
    var lastConsumedLaunchId by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(launchEventId) {
        if (launchEventId > 0 && launchEventId != lastConsumedLaunchId) {
            lastConsumedLaunchId = launchEventId
            currentDestination = initialDestination
            if (triggerNewProjectOnLaunch) pendingNewProject = true
            activeModal = WorkshopModalRoute.NONE
        }
    }

    LaunchedEffect(activeModal) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Long)
        viewModel.onAction(WorkshopAction.ClearStatusMessage)
    }

    val darkTheme =
        when (state.preferences.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    SystemBarsEdgeToEdgeEffect(useDarkTheme = darkTheme)
    LaunchedEffect(darkTheme) { onResolvedDarkTheme?.invoke(darkTheme) }

    KerfCraftTheme(darkTheme = darkTheme, dynamicColor = state.preferences.dynamicColor) {
        AppShellContent(
            state = state,
            currentDestination = currentDestination,
            activeModal = activeModal,
            initialLumberSubTab = initialLumberSubTab,
            launchEventId = launchEventId,
            pendingNewProject = pendingNewProject,
            snackbarHostState = snackbarHostState,
            onSelectDestination = { currentDestination = it },
            onSetModal = { activeModal = it },
            onConsumedNewProject = { pendingNewProject = false },
            onAction = viewModel::onAction,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppShellContent(
    state: WorkshopUiState,
    currentDestination: KerfDestination,
    activeModal: WorkshopModalRoute,
    initialLumberSubTab: LumberSubTab,
    launchEventId: Int,
    pendingNewProject: Boolean,
    snackbarHostState: SnackbarHostState,
    onSelectDestination: (KerfDestination) -> Unit,
    onSetModal: (WorkshopModalRoute) -> Unit,
    onConsumedNewProject: () -> Unit,
    onAction: (WorkshopAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (activeModal != WorkshopModalRoute.NONE) {
        BackHandler { onSetModal(WorkshopModalRoute.NONE) }
    }

    val barInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val showModalOverlay =
        activeModal == WorkshopModalRoute.SUBSCRIPTION ||
            (activeModal == WorkshopModalRoute.AUTH && state.supportsCloudAuth)

    Box(modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
        when {
            activeModal == WorkshopModalRoute.AUTH && state.supportsCloudAuth ->
                AuthScreen(
                    state = state,
                    onGoogleSignIn = { onAction(WorkshopAction.SignIn(it)) },
                    onEmailSignIn = { email, pwd -> onAction(WorkshopAction.SignInWithEmail(email, pwd)) },
                    onEmailSignUp = { name, email, pwd ->
                        onAction(WorkshopAction.SignUpWithEmail(name, email, pwd))
                    },
                    onSendPasswordReset = { email -> onAction(WorkshopAction.SendPasswordReset(email)) },
                    onClearError = { onAction(WorkshopAction.ClearAuthFeedback) },
                    onContinueOffline = { onSetModal(WorkshopModalRoute.NONE) },
                )

            activeModal == WorkshopModalRoute.SUBSCRIPTION ->
                SubscriptionScreen(
                    state = state,
                    onSelectPlan = { onAction(WorkshopAction.SelectBillingPlan(it)) },
                    onPurchasePlan = { plan, activity -> onAction(WorkshopAction.PurchasePlan(plan, activity)) },
                    onSetTier = { onAction(WorkshopAction.SetPreviewTier(it)) },
                    onRestorePurchases = { onAction(WorkshopAction.RestorePurchases) },
                    onBack = { onSetModal(WorkshopModalRoute.NONE) },
                )

            else ->
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = barInsets,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        KerfCraftTopBar(
                            isPro = state.isPro,
                            windowInsets = barInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
                        )
                    },
                    bottomBar = {
                        KerfCraftBottomBar(
                            current = currentDestination,
                            onSelect = onSelectDestination,
                            windowInsets = barInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        )
                    },
                ) { innerPadding ->
                    AppDestinationHost(
                        destination = currentDestination,
                        state = state,
                        initialLumberSubTab = initialLumberSubTab,
                        launchEventId = launchEventId,
                        pendingNewProject = pendingNewProject,
                        onConsumedNewProject = onConsumedNewProject,
                        onOpenAuth = { onSetModal(WorkshopModalRoute.AUTH) },
                        onOpenSubscription = { onSetModal(WorkshopModalRoute.SUBSCRIPTION) },
                        onAction = onAction,
                        modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
                    )
                }
        }

        if (showModalOverlay) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier =
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KerfCraftTopBar(isPro: Boolean, windowInsets: WindowInsets) {
    CenterAlignedTopAppBar(
        windowInsets = windowInsets,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )
                if (isPro) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.badge_pro),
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
private fun KerfCraftBottomBar(
    current: KerfDestination,
    onSelect: (KerfDestination) -> Unit,
    windowInsets: WindowInsets,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        windowInsets = windowInsets,
    ) {
        KerfDestination.entries.forEach { dest ->
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = current == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
    launchEventId: Int,
    pendingNewProject: Boolean,
    onConsumedNewProject: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onAction: (WorkshopAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appContext = LocalContext.current.applicationContext
    val saveableStateHolder = rememberSaveableStateHolder()
    Crossfade(targetState = destination, label = "kerfcraft_tab_fade") { activeDest ->
        saveableStateHolder.SaveableStateProvider(activeDest.name) {
            when (activeDest) {
                KerfDestination.CUT_MAP ->
                    CutMapScreen(
                        state = state,
                        openNewProjectOnLaunch = pendingNewProject,
                        onConsumedNewProjectTrigger = onConsumedNewProject,
                        onSelectProject = { onAction(WorkshopAction.SelectProject(it)) },
                        onCreateProject = { name, preset -> onAction(WorkshopAction.CreateProject(name, preset)) },
                        onApplyPreset = { onAction(WorkshopAction.ApplyStockPreset(it)) },
                        onSetEditingPartId = { onAction(WorkshopAction.SetEditingPartId(it)) },
                        onSavePart = { onAction(WorkshopAction.SavePart(it)) },
                        onDeletePart = { onAction(WorkshopAction.DeletePart(it)) },
                        onSelectSheet = { onAction(WorkshopAction.SelectSheet(it)) },
                        onSelectPlacedPart = { onAction(WorkshopAction.SelectPlacedPart(it)) },
                        onDismissOnboarding = { onAction(WorkshopAction.DismissOnboarding) },
                        onExportText = { onAction(WorkshopAction.ExportText(appContext)) },
                        onExportCsv = { onAction(WorkshopAction.ExportCsv(appContext)) },
                        onExportPdf = { onAction(WorkshopAction.ExportPdf(appContext)) },
                        onExportPng = { onAction(WorkshopAction.ExportPng(appContext)) },
                        modifier = modifier,
                    )
                KerfDestination.LUMBER ->
                    LumberScreen(
                        state = state,
                        initialSubTab = initialLumberSubTab,
                        launchEventId = launchEventId,
                        onAddLumberItem = { onAction(WorkshopAction.AddLumberItem(it)) },
                        onDeleteLumberItem = { onAction(WorkshopAction.DeleteLumberItem(it)) },
                        modifier = modifier,
                    )
                KerfDestination.SHOP ->
                    ShopProScreen(
                        state = state,
                        onOpenSubscription = onOpenSubscription,
                        onToggleStepDone = { onAction(WorkshopAction.ToggleCutStep(it)) },
                        onToggleUseOffcutsFirst = { onAction(WorkshopAction.SetUseOffcutsFirst(it)) },
                        onAddOffcut = { onAction(WorkshopAction.AddOffcut(it)) },
                        onSaveReusableDrop = { rect, sheetIdx ->
                            onAction(WorkshopAction.SaveReusableDrop(rect, sheetIdx))
                        },
                        onDeleteOffcut = { onAction(WorkshopAction.DeleteOffcut(it)) },
                        onRunAiAdvisor = { onAction(WorkshopAction.RunAiAdvisor) },
                        modifier = modifier,
                    )
                KerfDestination.SETTINGS ->
                    SettingsScreen(
                        state = state,
                        onAction = onAction,
                        onOpenAuth = onOpenAuth,
                        onOpenSubscription = onOpenSubscription,
                        modifier = modifier,
                    )
            }
        }
    }
}

@Composable
private fun SystemBarsEdgeToEdgeEffect(useDarkTheme: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val componentActivity = context.findComponentActivity()
    if (!view.isInEditMode) {
        DisposableEffect(componentActivity, view, useDarkTheme) {
            val barStyle =
                SystemBarStyle.auto(
                    lightScrim = AndroidColor.TRANSPARENT,
                    darkScrim = AndroidColor.TRANSPARENT,
                ) { useDarkTheme }
            componentActivity?.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            (componentActivity?.window ?: view.context.findActivity()?.window)?.let { window ->
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
            onDispose {}
        }
    }
}

internal tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
