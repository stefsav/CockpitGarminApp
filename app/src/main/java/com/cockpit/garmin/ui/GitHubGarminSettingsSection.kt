package com.cockpit.garmin.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.cockpit.garmin.data.GitHubSecretsUpdater
import com.cockpit.garmin.data.GitHubTokenStore
import kotlinx.coroutines.launch

@Composable
fun GitHubGarminSettingsSection(
    tokenStore: GitHubTokenStore,
    secretsUpdater: GitHubSecretsUpdater,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val repos = remember { listOf("stefsav/CockpitGarminApp", "stefsav/garmin-sync") }

    var patInput by remember { mutableStateOf(tokenStore.getPat().orEmpty()) }
    var patVisible by remember { mutableStateOf(false) }
    var hasSavedPat by remember { mutableStateOf(tokenStore.getPat() != null) }

    var garminJsonInput by remember { mutableStateOf("") }
    var isUpdating by remember { mutableStateOf(false) }
    var statusLines by remember { mutableStateOf<List<String>>(emptyList()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("GitHub & Tokens Garmin", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = patInput,
            onValueChange = { patInput = it },
            label = { Text("Fine-grained PAT GitHub") },
            singleLine = true,
            visualTransformation = if (patVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { patVisible = !patVisible }) {
                    Text(if (patVisible) "Masquer" else "Voir")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    tokenStore.savePat(patInput)
                    hasSavedPat = tokenStore.getPat() != null
                    statusLines = listOf("PAT enregistré de manière chiffrée.")
                },
                enabled = patInput.isNotBlank() && !isUpdating
            ) {
                Text("Enregistrer PAT")
            }

            OutlinedButton(
                onClick = {
                    tokenStore.clearPat()
                    patInput = ""
                    hasSavedPat = false
                    statusLines = listOf("PAT supprimé.")
                },
                enabled = hasSavedPat && !isUpdating
            ) {
                Text("Effacer")
            }
        }

        HorizontalDivider()

        Text("Renouveler GARMIN_DI_TOKEN_JSON", style = MaterialTheme.typography.titleSmall)

        OutlinedTextField(
            value = garminJsonInput,
            onValueChange = { garminJsonInput = it },
            label = { Text("Coller le JSON depuis Colab") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val rawJson = garminJsonInput.trim()
                isUpdating = true
                statusLines = listOf("Chiffrement et envoi en cours...")
                scope.launch {
                    val results = secretsUpdater.updateGarminTokenSecret(
                        repos = repos,
                        secretName = "GARMIN_DI_TOKEN_JSON",
                        secretValue = rawJson
                    )
                    val lines = results.map { (repo, res) ->
                        res.fold(
                            onSuccess = { "$repo : OK (secret mis à jour)" },
                            onFailure = { "$repo : ERREUR (${it.message})" }
                        )
                    }
                    statusLines = lines
                    if (results.values.all { it.isSuccess }) {
                        garminJsonInput = ""
                    }
                    isUpdating = false
                }
            },
            enabled = hasSavedPat && garminJsonInput.isNotBlank() && !isUpdating,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isUpdating) "Mise à jour..." else "Mettre à jour les 2 dépôts")
        }

        if (statusLines.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    statusLines.forEach { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
