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
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.platform.DistributionInfo

enum class LegalDocumentType {
    PRIVACY,
    TERMS,
    LICENSES,
}

@Composable
fun LegalDocumentDialog(
    docType: LegalDocumentType,
    onDismiss: () -> Unit,
) {
    val title =
        when (docType) {
            LegalDocumentType.PRIVACY -> "Privacy Policy"
            LegalDocumentType.TERMS -> "Terms of Service"
            LegalDocumentType.LICENSES -> "Open-Source Licenses"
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
                paragraphs.forEach { (heading, body) ->
                    if (heading.isNotEmpty()) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

private fun documentParagraphs(docType: LegalDocumentType): List<Pair<String, String>> = when (docType) {
    LegalDocumentType.PRIVACY -> listOf(
        "Offline-First Design" to
            "KerfCraft stores your cut lists, sheet presets, offcuts, and lumber tallies locally on your " +
            "device in a Room database. No account or internet access is required to use core tools.",
        "Zero Ads & Zero Trackers" to
            "KerfCraft contains zero third-party ad networks, telemetry SDKs, or cross-app tracking. " +
            if (DistributionInfo.IS_FOSS) {
                "This FOSS distribution includes zero Google Play Services or Firebase code and requires " +
                    "no internet permission."
            } else {
                "Optional cloud features are strictly separated from core offline functionality."
            },
        "Optional Cloud Sync & AI (Play Build)" to
            "If you choose to sign in on the Google Play build, your authentication session is scoped to " +
            "KerfCraft's isolated Identity Platform tenant and your backups are stored in KerfCraft's " +
            "dedicated Firestore database under your user ID. If you invoke the Pro AI Advisor, active " +
            "cut-plan dimensions are sent to Gemini via Firebase AI Logic to generate tips.",
        "Your Data Rights & Account Deletion" to
            "You can export a portable JSON backup of all projects at any time. Signed-in Play users " +
            "can permanently delete their cloud backup and authentication account directly in Settings " +
            "under Account & Cloud Sync -> Delete Account.",
    )
    LegalDocumentType.TERMS -> listOf(
        "1. Workshop Instrument Disclaimer" to
            "KerfCraft computes 2D sheet layouts, kerf clearances, rip/crosscut sequences, and board-foot " +
            "estimates for planning convenience. Always verify tape measurements, blade thickness, and " +
            "safe saw setup before cutting timber or sheet goods.",
        "2. Optional Accounts & Plans" to
            "Core cut-list optimization, calculators, and TXT/CSV/JSON exports remain free and offline. " +
            "Pro Workshop tools are managed via Google Play subscriptions when billing is active, and " +
            "can be cancelled anytime through Google Play.",
        "3. Open Source License" to
            "KerfCraft source code is licensed under the Apache License 2.0.",
    )
    LegalDocumentType.LICENSES -> listOf(
        "KerfCraft Application" to "Apache License 2.0 — Copyright (c) App Factory.",
        "Jetpack & Kotlin Libraries" to
            "Kotlin Standard Library, Coroutines, Serialization, AndroidX Core, Lifecycle, Room, " +
            "DataStore, Navigation Compose, Material 3, and Jetpack Glance — Apache License 2.0.",
        "Bundled Workshop Typography" to
            "Space Grotesk, Plus Jakarta Sans, and JetBrains Mono — SIL Open Font License (OFL 1.1).",
    )
}
