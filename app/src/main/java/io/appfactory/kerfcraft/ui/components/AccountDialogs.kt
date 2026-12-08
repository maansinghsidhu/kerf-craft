package io.appfactory.kerfcraft.ui.components

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.platform.DeleteAccountResult
import io.appfactory.kerfcraft.platform.DistributionInfo

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_logout_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_logout_button"),
            ) { Text(stringResource(R.string.dialog_logout_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepOneDialog(email: String, onDismiss: () -> Unit, onContinue: () -> Unit) {
    val context = LocalContext.current
    val deletionUrl = stringResource(R.string.url_account_deletion)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_delete_step1_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_delete_step1_body, email),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!DistributionInfo.IS_FOSS) {
                    TextButton(
                        onClick = { openExternalUrl(context, deletionUrl) },
                        modifier = Modifier.testTag("delete_dialog_portal_link_button"),
                    ) {
                        Text(stringResource(R.string.label_account_deletion_portal))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onContinue,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_account_step1_continue"),
            ) { Text(stringResource(R.string.action_continue)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.dialog_delete_keep)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepTwoDialog(onDismiss: () -> Unit, onConfirmPermanentDelete: () -> Unit) {
    var confirmInput by rememberSaveable { mutableStateOf("") }
    val deleteKeyword = stringResource(R.string.dialog_delete_keyword)
    val canDelete = confirmInput.trim().equals(deleteKeyword, ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = false),
        modifier = Modifier.systemBarsPadding().imePadding().semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_delete_step2_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.dialog_delete_step2_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { confirmInput = it },
                    label = { Text(stringResource(R.string.dialog_delete_type_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("delete_confirm_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirmPermanentDelete,
                enabled = canDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_account_step2_confirm"),
            ) { Text(stringResource(R.string.dialog_delete_forever)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ReauthenticateForDeleteDialog(
    request: DeleteAccountResult.RequiresRecentLogin,
    activity: Activity?,
    onDismiss: () -> Unit,
    onReauthWithPassword: (String) -> Unit,
    onReauthWithGoogle: (Activity?) -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(decorFitsSystemWindows = false),
        modifier = Modifier.systemBarsPadding().imePadding().semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (request.requiresPassword) {
                        stringResource(R.string.dialog_reauth_password_body, request.email)
                    } else {
                        stringResource(R.string.dialog_reauth_google_body, request.email)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (request.requiresPassword) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.dialog_reauth_password_label)) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reauth_password_input"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (request.requiresPassword) {
                        onReauthWithPassword(password)
                    } else {
                        onReauthWithGoogle(activity)
                    }
                },
                enabled = !request.requiresPassword || password.length >= 6,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("reauth_confirm_delete_button"),
            ) {
                Text(
                    stringResource(
                        if (request.requiresPassword) {
                            R.string.dialog_reauth_verify_delete
                        } else {
                            R.string.dialog_reauth_continue_google
                        },
                    ),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearCacheConfirmationDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_clear_cache_title)) },
        text = {
            Text(
                text = stringResource(R.string.dialog_clear_cache_body),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("clear_cache_confirm_button"),
            ) { Text(stringResource(R.string.dialog_clear_cache_confirm)) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("clear_cache_cancel_button"),
            ) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
