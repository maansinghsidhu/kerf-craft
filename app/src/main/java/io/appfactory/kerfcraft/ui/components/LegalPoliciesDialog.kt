package io.appfactory.kerfcraft.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.platform.DistributionInfo
import io.appfactory.kerfcraft.ui.LegalDocumentType

@Composable
fun LegalDocumentDialog(docType: LegalDocumentType, onDismiss: () -> Unit) {
    val title = when (docType) {
        LegalDocumentType.PRIVACY -> stringResource(R.string.settings_privacy_policy)
        LegalDocumentType.TERMS -> stringResource(R.string.settings_terms_service)
        LegalDocumentType.LICENSES -> stringResource(R.string.settings_open_source_licenses)
    }
    val paragraphs = documentParagraphs(docType)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                paragraphs.forEach { (headingRes, bodyRes) ->
                    Text(stringResource(headingRes), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(bodyRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

private fun documentParagraphs(docType: LegalDocumentType): List<Pair<Int, Int>> = when (docType) {
    LegalDocumentType.PRIVACY -> listOf(
        R.string.legal_privacy_h1 to R.string.legal_privacy_b1,
        R.string.legal_privacy_h2 to
            if (DistributionInfo.IS_FOSS) R.string.legal_privacy_b2_foss else R.string.legal_privacy_b2_play,
        R.string.legal_privacy_h3 to R.string.legal_privacy_b3,
        R.string.legal_privacy_h4 to R.string.legal_privacy_b4,
    )
    LegalDocumentType.TERMS -> listOf(
        R.string.legal_terms_h1 to R.string.legal_terms_b1,
        R.string.legal_terms_h2 to R.string.legal_terms_b2,
        R.string.legal_terms_h3 to R.string.legal_terms_b3,
    )
    LegalDocumentType.LICENSES -> listOf(
        R.string.legal_licenses_h1 to R.string.legal_licenses_b1,
        R.string.legal_licenses_h2 to R.string.legal_licenses_b2,
        R.string.legal_licenses_h3 to R.string.legal_licenses_b3,
    )
}
