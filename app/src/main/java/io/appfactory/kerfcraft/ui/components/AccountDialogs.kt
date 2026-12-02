package io.appfactory.kerfcraft.ui.components

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.platform.DeleteAccountResult

@Composable
fun LogoutConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign Out?") },
        text = {
            Text(
                text =
                "Your cut projects, parts, offcuts, and lumber tallies stay safely on this device. " +
                    "Cloud sync pauses until you sign back in.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_logout_button"),
            ) {
                Text("Sign Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun DeleteAccountStepOneDialog(
    email: String,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Cloud Account?") },
        text = {
            Text(
                text =
                "This permanently deletes your cloud account ($email) and all synced workshop backups. " +
                    "On-device projects remain unless you uninstall the app.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(
                onClick = onContinue,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_account_step1_continue"),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Account") }
        },
    )
}

@Composable
fun DeleteAccountStepTwoDialog(
    onDismiss: () -> Unit,
    onConfirmPermanentDelete: () -> Unit,
) {
    var confirmInput by rememberSaveable { mutableStateOf("") }
    val canDelete = confirmInput.trim().equals("DELETE", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Permanent Deletion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text =
                    "This cannot be undone. Type DELETE below to permanently remove your cloud data and account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { confirmInput = it },
                    label = { Text("Type DELETE") },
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
            ) {
                Text("Delete Forever")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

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
        title = { Text("Verify Identity to Delete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text =
                    if (request.requiresPassword) {
                        "For your security, enter your password for ${request.email} " +
                            "before deleting your cloud data."
                    } else {
                        "For your security, re-confirm with Google (${request.email}) " +
                            "before deleting your cloud data."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (request.requiresPassword) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Account Password") },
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
                Text(if (request.requiresPassword) "Verify & Delete" else "Continue with Google")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ClearCacheConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Export Cache?") },
        text = {
            Text(
                text = "Removes temporary exported PDF, PNG, CSV, TXT, and backup files from app cache. " +
                    "Your saved projects and offcuts are untouched.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Clear Cache") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
