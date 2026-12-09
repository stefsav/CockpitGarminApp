package com.cockpit.garmin

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import org.json.JSONObject
import java.io.File
import java.util.UUID

private object CockpitPalette {
    val background = Color(0xFF0A0D12)
    val card = Color(0xFF141922)
    val cardElevated = Color(0xFF1B2230)
    val accent = Color(0xFF38BDF8)
    val textPrimary = Color(0xFFF8FAFC)
    val textSecondary = Color(0xFF94A3B8)
    val border = Color(0xFF263042)
}

@Composable
fun CockpitScreen(
    state: CockpitUiState,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var officialRace by remember(context) {
        mutableStateOf(loadOfficialRaceFromStorage(context))
    }
    var showOfficialRacePage by remember { mutableStateOf(false) }

    LaunchedEffect(officialRace) {
        saveOfficialRaceToStorage(context, officialRace)
    }

    if (showOfficialRacePage) {
        BackHandler(enabled = true) {
            showOfficialRacePage = false
        }

        OfficialRaceDetailScreen(
            race = officialRace,
            onBack = { showOfficialRacePage = false },
            onSaveRace = { updatedRace ->
                officialRace = updatedRace
                saveOfficialRaceToStorage(context, updatedRace)
            },
            modifier = modifier
        )
    } else {
        val hasAnyData = remember(state) {
            state.payload.summaryText.isNotBlank() ||
                state.payload.rawJson.isNotBlank() ||
                state.payload.activities.isNotEmpty() ||
                state.payload.disciplines.isNotEmpty() ||
                state.payload.agenda.goals.isNotEmpty() ||
                state.payload.weatherSaintMaurice.slots.isNotEmpty() ||
                state.payload.weatherGrasse.slots.isNotEmpty() ||
                state.payload.totalDistanceKm > 0.0 ||
                state.payload.totalElevationGainM > 0
        }

        Surface(
            color = CockpitPalette.background,
            modifier = modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "COCKPIT GARMIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = CockpitPalette.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tableau de bord",
                            style = MaterialTheme.typography.headlineSmall,
                            color = CockpitPalette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onRefresh,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = CockpitPalette.accent
                        )
                    ) {
                        Text("Actualiser")
                    }
                }

                if (state.isLoading && !hasAnyData) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CockpitPalette.card),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RunnerSyncGif()
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Synchronisation en cours...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CockpitPalette.textPrimary
                                )
                                Text(
                                    text = "Chargement des données Garmin et du cockpit",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CockpitPalette.textSecondary
                                )
                            }
                        }
                    }
                }

                OfficialRaceCard(
                    race = officialRace,
                    onOpenRacePage = { showOfficialRacePage = true }
                )

                if (state.payload.summaryText.isNotBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CockpitPalette.card),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "RÉSUMÉ",
                                style = MaterialTheme.typography.labelSmall,
                                color = CockpitPalette.accent
                            )
                            Text(
                                text = state.payload.summaryText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CockpitPalette.textPrimary
                            )
                        }
                    }
                }

                if (state.payload.totalDistanceKm > 0.0 || state.payload.totalElevationGainM > 0 || state.payload.activities.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CockpitPalette.card),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ACTIVITÉS",
                                style = MaterialTheme.typography.labelSmall,
                                color = CockpitPalette.accent
                            )
                            Text(
                                text = "${String.format("%.1f", state.payload.totalDistanceKm)} km • +${state.payload.totalElevationGainM} m D+ • ${state.payload.activities.size} activité(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CockpitPalette.textPrimary
                            )
                            state.payload.activities.take(3).forEach { activity ->
                                Text(
                                    text = "• ${activity.title.ifBlank { activity.type }} (${activity.date})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CockpitPalette.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RunnerSyncGif(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gifImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    Image(
        painter = rememberAsyncImagePainter(
            model = R.drawable.runner_sync,
            imageLoader = gifImageLoader
        ),
        contentDescription = "Synchronisation en cours",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(52.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}

@Composable
fun OfficialRaceCard(
    race: OfficialRace?,
    onOpenRacePage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onOpenRacePage,
        colors = CardDefaults.cardColors(containerColor = CockpitPalette.card),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "COURSE OFFICIELLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CockpitPalette.accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = race?.name?.takeIf { it.isNotBlank() } ?: "Aucune course enregistrée",
                        style = MaterialTheme.typography.titleMedium,
                        color = CockpitPalette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    val detailsLine = race?.let {
                        listOfNotNull(
                            it.dateLabel.takeIf { s -> s.isNotBlank() },
                            it.distanceLabel.takeIf { s -> s.isNotBlank() },
                            it.location.takeIf { s -> s.isNotBlank() }
                        ).joinToString(" • ")
                    }.orEmpty()

                    Text(
                        text = detailsLine.ifBlank {
                            "Toucher pour ajouter dossard, infos et photos"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CockpitPalette.textSecondary
                    )
                }

                if (race != null && race.bibNumber.isNotBlank()) {
                    Surface(
                        color = CockpitPalette.accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "DOSSARD",
                                style = MaterialTheme.typography.labelSmall,
                                color = CockpitPalette.accent
                            )
                            Text(
                                text = "#${race.bibNumber}",
                                style = MaterialTheme.typography.titleLarge,
                                color = CockpitPalette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            val hasBibPhoto = !race?.bibPhotoPath.isNullOrBlank()
            val hasMedalPhoto = !race?.medalPhotoPath.isNullOrBlank()
            if (race != null && (hasBibPhoto || hasMedalPhoto)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasBibPhoto) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AsyncImage(
                                model = File(race.bibPhotoPath!!),
                                contentDescription = "Photo du dossard",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = "Dossard",
                                style = MaterialTheme.typography.labelSmall,
                                color = CockpitPalette.textSecondary
                            )
                        }
                    }

                    if (hasMedalPhoto) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AsyncImage(
                                model = File(race.medalPhotoPath!!),
                                contentDescription = "Photo de la médaille",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = "Médaille",
                                style = MaterialTheme.typography.labelSmall,
                                color = CockpitPalette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfficialRaceDetailScreen(
    race: OfficialRace?,
    onBack: () -> Unit,
    onSaveRace: (OfficialRace) -> Unit,
    modifier: Modifier = Modifier
) {
    val baseRace = remember(race?.id) {
        race ?: OfficialRace(
            id = UUID.randomUUID().toString(),
            name = "",
            dateLabel = "",
            bibNumber = ""
        )
    }

    var name by remember(baseRace.id) { mutableStateOf(baseRace.name) }
    var dateLabel by remember(baseRace.id) { mutableStateOf(baseRace.dateLabel) }
    var bibNumber by remember(baseRace.id) { mutableStateOf(baseRace.bibNumber) }
    var distanceLabel by remember(baseRace.id) { mutableStateOf(baseRace.distanceLabel) }
    var location by remember(baseRace.id) { mutableStateOf(baseRace.location) }
    var targetTime by remember(baseRace.id) { mutableStateOf(baseRace.targetTime) }
    var notes by remember(baseRace.id) { mutableStateOf(baseRace.notes) }
    var bibPhotoPath by remember(baseRace.id) { mutableStateOf(baseRace.bibPhotoPath) }
    var medalPhotoPath by remember(baseRace.id) { mutableStateOf(baseRace.medalPhotoPath) }

    fun currentSnapshot(): OfficialRace = baseRace.copy(
        name = name.trim(),
        dateLabel = dateLabel.trim(),
        bibNumber = bibNumber.trim(),
        distanceLabel = distanceLabel.trim(),
        location = location.trim(),
        targetTime = targetTime.trim(),
        notes = notes.trim(),
        bibPhotoPath = bibPhotoPath,
        medalPhotoPath = medalPhotoPath
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = CockpitPalette.textPrimary,
        unfocusedTextColor = CockpitPalette.textPrimary,
        focusedLabelColor = CockpitPalette.accent,
        unfocusedLabelColor = CockpitPalette.textSecondary,
        focusedBorderColor = CockpitPalette.accent,
        unfocusedBorderColor = CockpitPalette.border,
        cursorColor = CockpitPalette.accent
    )

    Surface(
        color = CockpitPalette.background,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text(
                        text = "← Retour",
                        color = CockpitPalette.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "Course officielle",
                    style = MaterialTheme.typography.titleLarge,
                    color = CockpitPalette.textPrimary,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = {
                        onSaveRace(currentSnapshot())
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CockpitPalette.accent,
                        contentColor = CockpitPalette.background
                    )
                ) {
                    Text("Valider", fontWeight = FontWeight.SemiBold)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = CockpitPalette.card),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "INFORMATIONS & DOSSARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = CockpitPalette.accent
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nom de la course") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = bibNumber,
                            onValueChange = { bibNumber = it },
                            label = { Text("N° dossard") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = dateLabel,
                            onValueChange = { dateLabel = it },
                            label = { Text("Date") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = distanceLabel,
                            onValueChange = { distanceLabel = it },
                            label = { Text("Distance") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetTime,
                            onValueChange = { targetTime = it },
                            label = { Text("Objectif / Temps") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Lieu") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (SAS, retrait dossard, ravitaillement...)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            RacePhotoSelectorCard(
                title = "Photo du dossard",
                photoPath = bibPhotoPath,
                filePrefix = "dossard_${baseRace.id}",
                onPhotoSelected = { savedPath ->
                    bibPhotoPath = savedPath
                    onSaveRace(currentSnapshot().copy(bibPhotoPath = savedPath))
                },
                onRemovePhoto = {
                    bibPhotoPath = null
                    onSaveRace(currentSnapshot().copy(bibPhotoPath = null))
                }
            )

            RacePhotoSelectorCard(
                title = "Photo de la médaille",
                photoPath = medalPhotoPath,
                filePrefix = "medaille_${baseRace.id}",
                onPhotoSelected = { savedPath ->
                    medalPhotoPath = savedPath
                    onSaveRace(currentSnapshot().copy(medalPhotoPath = savedPath))
                },
                onRemovePhoto = {
                    medalPhotoPath = null
                    onSaveRace(currentSnapshot().copy(medalPhotoPath = null))
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun RacePhotoSelectorCard(
    title: String,
    photoPath: String?,
    filePrefix: String,
    onPhotoSelected: (String) -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            saveRacePhotoToInternalStorage(context, uri, filePrefix)?.let(onPhotoSelected)
        }
    }

    val takePhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val uriToRead = pendingCameraUri
        if (success && uriToRead != null) {
            saveRacePhotoToInternalStorage(context, uriToRead, filePrefix)?.let(onPhotoSelected)
        }
        pendingCameraUri = null
    }

    fun launchCamera() {
        val tempFile = File.createTempFile("${filePrefix}_cam_", ".jpg", context.cacheDir)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        pendingCameraUri = uri
        takePhotoLauncher.launch(uri)
    }

    fun launchFilePicker() {
        pickFileLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    if (showSourceDialog) {
        AlertDialog(
            onDismissRequest = { showSourceDialog = false },
            containerColor = CockpitPalette.cardElevated,
            titleContentColor = CockpitPalette.textPrimary,
            textContentColor = CockpitPalette.textSecondary,
            title = { Text(text = title) },
            text = { Text(text = "Prendre une photo avec l'appareil photo ou choisir un fichier existant :") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSourceDialog = false
                        launchCamera()
                    }
                ) {
                    Text("Appareil photo", color = CockpitPalette.accent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSourceDialog = false
                        launchFilePicker()
                    }
                ) {
                    Text("Choisir un fichier", color = CockpitPalette.accent)
                }
            }
        )
    }

    Card(
        onClick = { showSourceDialog = true },
        colors = CardDefaults.cardColors(containerColor = CockpitPalette.card),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = CockpitPalette.accent,
                    fontWeight = FontWeight.Bold
                )
                if (!photoPath.isNullOrBlank()) {
                    TextButton(onClick = onRemovePhoto) {
                        Text("Retirer", color = CockpitPalette.textSecondary)
                    }
                }
            }

            if (!photoPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(photoPath),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CockpitPalette.cardElevated)
                ) {
                    Text(
                        text = "Aucune photo enregistrée",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CockpitPalette.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { launchCamera() },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = CockpitPalette.accent
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Appareil photo")
                }

                OutlinedButton(
                    onClick = { launchFilePicker() },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = CockpitPalette.accent
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Choisir un fichier")
                }
            }
        }
    }
}

private fun officialRaceStorageFile(context: Context): File =
    File(context.filesDir, "official_race.json")

private fun saveOfficialRaceToStorage(context: Context, race: OfficialRace?) {
    runCatching {
        val file = officialRaceStorageFile(context)
        if (race == null) {
            if (file.exists()) file.delete()
            return
        }
        val json = JSONObject().apply {
            put("id", race.id)
            put("name", race.name)
            put("dateLabel", race.dateLabel)
            put("bibNumber", race.bibNumber)
            put("distanceLabel", race.distanceLabel)
            put("location", race.location)
            put("targetTime", race.targetTime)
            put("notes", race.notes)
            put("bibPhotoPath", race.bibPhotoPath ?: JSONObject.NULL)
            put("medalPhotoPath", race.medalPhotoPath ?: JSONObject.NULL)
        }
        file.writeText(json.toString())
    }
}

private fun loadOfficialRaceFromStorage(context: Context): OfficialRace? {
    return runCatching {
        val file = officialRaceStorageFile(context)
        if (!file.exists()) return null
        val json = JSONObject(file.readText())
        OfficialRace(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = json.optString("name"),
            dateLabel = json.optString("dateLabel"),
            bibNumber = json.optString("bibNumber"),
            distanceLabel = json.optString("distanceLabel"),
            location = json.optString("location"),
            targetTime = json.optString("targetTime"),
            notes = json.optString("notes"),
            bibPhotoPath = json.optString("bibPhotoPath").takeIf { it.isNotBlank() && it != "null" },
            medalPhotoPath = json.optString("medalPhotoPath").takeIf { it.isNotBlank() && it != "null" }
        )
    }.getOrNull()
}
