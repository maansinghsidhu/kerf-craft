package io.appfactory.kerfcraft.ui.screens

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.appfactory.kerfcraft.BuildConfig
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.ui.WorkshopUiState
import io.appfactory.kerfcraft.ui.components.WorkshopBlueprintHero
import io.appfactory.kerfcraft.ui.findActivity

@Composable
fun AuthScreen(
    state: WorkshopUiState,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onClearError: () -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialSuccessTick by rememberSaveable { mutableIntStateOf(state.authSuccessTick) }
    var resetTargetEmail by rememberSaveable { mutableStateOf("") }
    var showForgotDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.authSuccessTick) {
        if (state.authSuccessTick > initialSuccessTick) onContinueOffline()
    }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("auth_screen"),
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        topBar = { AuthTopBar(onContinueOffline = onContinueOffline) },
    ) { innerPadding ->
        AuthFormBody(
            state = state,
            onGoogleSignIn = onGoogleSignIn,
            onEmailSignIn = onEmailSignIn,
            onEmailSignUp = onEmailSignUp,
            onClearError = onClearError,
            onOpenForgotDialog = { currentEmail ->
                resetTargetEmail = currentEmail
                showForgotDialog = true
            },
            onContinueOffline = onContinueOffline,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        )
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = resetTargetEmail,
            onDismiss = { showForgotDialog = false },
            onSend = { targetEmail ->
                showForgotDialog = false
                onSendPasswordReset(targetEmail)
            },
        )
    }
}

@Composable
private fun AuthFormBody(
    state: WorkshopUiState,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onClearError: () -> Unit,
    onOpenForgotDialog: (String) -> Unit,
    onContinueOffline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current.findActivity()
    var isCreateAccount by rememberSaveable { mutableStateOf(false) }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        WorkshopBlueprintHero(
            title = stringResource(R.string.auth_hero_title),
            subtitle = stringResource(R.string.auth_hero_subtitle),
            badgeText = stringResource(R.string.auth_hero_badge),
        )
        if (!state.isFirebaseConfigured && BuildConfig.DEBUG) OfflinePreviewNoticeBanner()
        GoogleSignInButton(
            enabled = !state.isAuthBusy,
            onClick = {
                localError = null
                onClearError()
                onGoogleSignIn(activity)
            },
        )
        EmailSectionDivider()
        AuthModeSegmentedRow(
            isCreateAccount = isCreateAccount,
            onSelect = { createMode ->
                isCreateAccount = createMode
                localError = null
                onClearError()
            },
        )
        AuthEmailFormSection(
            isCreateAccount = isCreateAccount,
            isBusy = state.isAuthBusy,
            remoteError = state.authError,
            localError = localError,
            onLocalError = { localError = it },
            onClearError = onClearError,
            onEmailSignIn = onEmailSignIn,
            onEmailSignUp = onEmailSignUp,
            onOpenForgotDialog = onOpenForgotDialog,
            onContinueOffline = onContinueOffline,
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AuthEmailFormSection(
    isCreateAccount: Boolean,
    isBusy: Boolean,
    remoteError: String?,
    localError: String?,
    onLocalError: (String?) -> Unit,
    onClearError: () -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onOpenForgotDialog: (String) -> Unit,
    onContinueOffline: () -> Unit,
) {
    val context = LocalContext.current
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    AuthEmailFields(
        isCreateAccount = isCreateAccount,
        displayName = displayName,
        email = email,
        password = password,
        confirmPassword = confirmPassword,
        onDisplayNameChange = { displayName = it },
        onEmailChange = {
            email = it
            onLocalError(null)
        },
        onPasswordChange = {
            password = it
            onLocalError(null)
        },
        onConfirmPasswordChange = {
            confirmPassword = it
            onLocalError(null)
        },
        onForgotPassword = { onOpenForgotDialog(email) },
    )
    AuthSubmitFooter(
        isCreateAccount = isCreateAccount,
        isBusy = isBusy,
        errorText = localError ?: remoteError,
        onSubmit = {
            onClearError()
            val cleanEmail = email.trim()
            val validation = validateAuthInputs(context, cleanEmail, password, confirmPassword, isCreateAccount)
            onLocalError(validation)
            if (validation == null) {
                if (isCreateAccount) {
                    onEmailSignUp(displayName, cleanEmail, password)
                } else {
                    onEmailSignIn(cleanEmail, password)
                }
            }
        },
        onContinueOffline = onContinueOffline,
    )
}

private fun validateAuthInputs(
    context: Context,
    cleanEmail: String,
    password: String,
    confirmPassword: String,
    isCreateAccount: Boolean,
): String? = when {
    cleanEmail.isEmpty() || !cleanEmail.contains("@") -> context.getString(R.string.auth_err_invalid_email)
    password.length < 6 -> context.getString(R.string.auth_err_short_password)
    isCreateAccount && password != confirmPassword -> context.getString(R.string.auth_err_password_mismatch)
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthTopBar(onContinueOffline: () -> Unit) {
    TopAppBar(
        windowInsets =
        WindowInsets.systemBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
        title = { Text(stringResource(R.string.auth_topbar_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onContinueOffline, modifier = Modifier.testTag("auth_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_auth_back))
            }
        },
        actions = {
            TextButton(onClick = onContinueOffline, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.auth_not_now), maxLines = 1)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )
}

@Composable
private fun OfflinePreviewNoticeBanner() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Outlined.CloudDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                text = stringResource(R.string.auth_offline_preview_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun GoogleSignInButton(enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("auth_google_button"),
    ) {
        Icon(Icons.Outlined.AccountCircle, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.auth_continue_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EmailSectionDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AuthModeSegmentedRow(isCreateAccount: Boolean, onSelect: (Boolean) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AuthModePill(
                label = stringResource(R.string.auth_sign_in),
                selected = !isCreateAccount,
                onClick = { onSelect(false) },
                modifier = Modifier.weight(1f).testTag("auth_mode_signin"),
            )
            AuthModePill(
                label = stringResource(R.string.auth_create_account),
                selected = isCreateAccount,
                onClick = { onSelect(true) },
                modifier = Modifier.weight(1f).testTag("auth_mode_signup"),
            )
        }
    }
}

@Composable
private fun AuthModePill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AuthEmailFields(
    isCreateAccount: Boolean,
    displayName: String,
    email: String,
    password: String,
    confirmPassword: String,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onForgotPassword: () -> Unit,
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }

    if (isCreateAccount) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text(stringResource(R.string.auth_workshop_name)) },
            placeholder = { Text(stringResource(R.string.auth_workshop_name_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
        )
    }
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text(stringResource(R.string.auth_email_label)) },
        placeholder = { Text(stringResource(R.string.auth_email_placeholder)) },
        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
    )
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_password_label)) },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(
                onClick = { showPassword = !showPassword },
                modifier = Modifier.testTag("auth_toggle_password"),
            ) {
                Icon(
                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription =
                    stringResource(if (showPassword) R.string.cd_hide_password else R.string.cd_show_password),
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
    )
    if (isCreateAccount) {
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = { Text(stringResource(R.string.auth_confirm_password_label)) },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("auth_confirm_password_input"),
        )
    } else {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onForgotPassword, modifier = Modifier.testTag("auth_forgot_password")) {
                Text(stringResource(R.string.auth_forgot_password), maxLines = 1)
            }
        }
    }
}

@Composable
private fun AuthSubmitFooter(
    isCreateAccount: Boolean,
    isBusy: Boolean,
    errorText: String?,
    onSubmit: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    if (!errorText.isNullOrBlank()) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth().testTag("auth_error_banner"),
        ) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
    Button(
        onClick = onSubmit,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("auth_submit_button"),
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(
                stringResource(if (isCreateAccount) R.string.auth_create_account else R.string.auth_sign_in),
                maxLines = 1,
            )
        }
    }
    OutlinedButton(
        onClick = onContinueOffline,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auth_continue_offline"),
    ) {
        Text(stringResource(R.string.auth_continue_offline), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = false),
        modifier = Modifier.systemBarsPadding().imePadding().semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.auth_reset_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.auth_reset_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("forgot_password_email_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSend(resetEmail.trim()) },
                modifier = Modifier.testTag("forgot_password_send_button"),
            ) { Text(stringResource(R.string.auth_reset_send)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
