package com.cockpit.garmin

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

private const val MAIN_RACES_FILENAME = "official_races.json"
private const val AUTO_BACKUP_FILENAME = "official_races_auto_backup.json"

private fun mainRacesFile(context: Context): File =
    File(context.filesDir, MAIN_RACES_FILENAME)

private fun autoBackupFile(context: Context): File =
    File(context.filesDir, AUTO_BACKUP_FILENAME)

private fun encodePhotoToBase64(photoPath: String?): String? {
    if (photoPath.isNullOrBlank()) return null
    return runCatching {
        val file = File(photoPath)
        if (!file.exists() || file.length() <= 0L) return null
        Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
    }.getOrNull()
}

private fun decodeBase64ToPhotoFile(
    context: Context,
    base64Str: String?,
    prefix: String
): String? {
    if (base64Str.isNullOrBlank() || base64Str == "null") return null
    return runCatching {
        val bytes = Base64.decode(base64Str, Base64.DEFAULT)
        if (bytes.isEmpty() || BitmapFactory.decodeByteArray(bytes, 0, bytes.size) == null) {
            return null
        }
        val photosDir = File(context.filesDir, "race_photos").apply { mkdirs() }
        val outFile = File(photosDir, "${prefix}_restored.jpg")
        outFile.writeBytes(bytes)
        outFile.absolutePath
    }.getOrNull()
}

private fun raceToJson(
    race: OfficialRace,
    includePhotosBase64: Boolean
): JSONObject = JSONObject().apply {
    put("id", race.id)
    put("name", race.name)
    put("dateLabel", race.dateLabel)
    put("bibNumber", race.bibNumber)
    put("categoryRank", race.categoryRank)
    put("distanceLabel", race.distanceLabel)
    put("location", race.location)
    put("targetTime", race.targetTime)
    put("notes", race.notes)
    put("bibPhotoPath", race.bibPhotoPath ?: JSONObject.NULL)
    put("medalPhotoPath", race.medalPhotoPath ?: JSONObject.NULL)
    if (includePhotosBase64) {
        put("bibPhotoBase64", encodePhotoToBase64(race.bibPhotoPath) ?: JSONObject.NULL)
        put("medalPhotoBase64", encodePhotoToBase64(race.medalPhotoPath) ?: JSONObject.NULL)
    }
}

/**
 * Sauvegarde immédiate du fichier principal + sauvegarde de secours automatique (avec photos encodées).
 */
fun saveOfficialRacesWithAutoBackup(
    context: Context,
    races: List<OfficialRace>,
    includePhotosInBackup: Boolean = true
) {
    runCatching {
        val mainArr = JSONArray()
        for (race in races) {
            mainArr.put(raceToJson(race, includePhotosBase64 = false))
        }
        mainRacesFile(context).writeText(mainArr.toString())

        val backupArr = JSONArray()
        for (race in races) {
            backupArr.put(raceToJson(race, includePhotosBase64 = includePhotosInBackup))
        }
        val root = JSONObject().apply {
            put("version", 1)
            put("savedAtEpochMs", System.currentTimeMillis())
            put("races", backupArr)
        }
        autoBackupFile(context).writeText(root.toString())
    }
}

/**
 * Charge les courses officielles depuis le stockage principal, ou restaure automatiquement
 * depuis la sauvegarde de secours si le fichier principal est absent ou vide.
 */
fun loadOrRestoreOfficialRaces(context: Context): List<OfficialRace> {
    val mainFile = mainRacesFile(context)
    if (mainFile.exists() && mainFile.length() > 0L) {
        val loaded = parseRacesFromJson(context, runCatching { mainFile.readText() }.getOrDefault(""), restorePhotos = false)
        if (loaded.isNotEmpty()) return loaded
    }

    val backupFile = autoBackupFile(context)
    if (backupFile.exists() && backupFile.length() > 0L) {
        val restored = parseRacesFromJson(context, runCatching { backupFile.readText() }.getOrDefault(""), restorePhotos = true)
        if (restored.isNotEmpty()) {
            saveOfficialRacesWithAutoBackup(context, restored, includePhotosInBackup = true)
            return restored
        }
    }
    return emptyList()
}

/**
 * Construit le JSON léger (sans photos) pour la synchronisation parallèle entre terminaux.
 */
fun buildRacesSyncJson(races: List<OfficialRace>): String {
    val arr = JSONArray()
    for (race in races) {
        arr.put(raceToJson(race, includePhotosBase64 = false))
    }
    return JSONObject().apply {
        put("updatedAtEpochMs", System.currentTimeMillis())
        put("races", arr)
    }.toString()
}

/**
 * Construit le fichier complet de sauvegarde de secours (avec photos) pour export externe.
 */
fun buildFullBackupJson(races: List<OfficialRace>): String {
    val arr = JSONArray()
    for (race in races) {
        arr.put(raceToJson(race, includePhotosBase64 = true))
    }
    return JSONObject().apply {
        put("version", 1)
        put("exportedAtEpochMs", System.currentTimeMillis())
        put("races", arr)
    }.toString()
}

fun exportBackupToUri(context: Context, targetUri: Uri, races: List<OfficialRace>): Boolean {
    return runCatching {
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            out.write(buildFullBackupJson(races).toByteArray(Charsets.UTF_8))
        } != null
    }.getOrDefault(false)
}

fun importBackupFromUri(context: Context, sourceUri: Uri): List<OfficialRace> {
    return runCatching {
        val text = context.contentResolver.openInputStream(sourceUri)
            ?.bufferedReader(Charsets.UTF_8)
            ?.use { it.readText() }
            ?: return emptyList()
        parseRacesFromJson(context, text, restorePhotos = true)
    }.getOrDefault(emptyList())
}

fun parseRacesFromJson(
    context: Context,
    jsonText: String,
    restorePhotos: Boolean
): List<OfficialRace> {
    if (jsonText.isBlank()) return emptyList()
    return runCatching {
        val trimmed = jsonText.trim()
        val arr = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("races") ?: JSONArray()
        }

        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank {
                    "race_${obj.optString("dateLabel")}_${obj.optString("name")}".hashCode().toString()
                }

                val existingBibPath = obj.optString("bibPhotoPath")
                    .takeIf { it.isNotBlank() && it != "null" && File(it).exists() }
                val existingMedalPath = obj.optString("medalPhotoPath")
                    .takeIf { it.isNotBlank() && it != "null" && File(it).exists() }

                val bibPath = existingBibPath ?: if (restorePhotos) {
                    decodeBase64ToPhotoFile(context, obj.optString("bibPhotoBase64"), "dossard_$id")
                } else {
                    null
                }
                val medalPath = existingMedalPath ?: if (restorePhotos) {
                    decodeBase64ToPhotoFile(context, obj.optString("medalPhotoBase64"), "medaille_$id")
                } else {
                    null
                }

                add(
                    OfficialRace(
                        id = id,
                        name = obj.optString("name"),
                        dateLabel = obj.optString("dateLabel"),
                        bibNumber = obj.optString("bibNumber"),
                        categoryRank = obj.optString("categoryRank"),
                        distanceLabel = obj.optString("distanceLabel"),
                        location = obj.optString("location"),
                        targetTime = obj.optString("targetTime"),
                        notes = obj.optString("notes"),
                        bibPhotoPath = bibPath,
                        medalPhotoPath = medalPath
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

/**
 * Fusionne sans perte les données locales et distantes entre plusieurs terminaux.
 */
fun mergeRacesParallel(
    localRaces: List<OfficialRace>,
    remoteRaces: List<OfficialRace>
): List<OfficialRace> {
    fun keyOf(r: OfficialRace): String =
        "${r.name.trim().lowercase(Locale.FRANCE)}|${r.dateLabel.trim().lowercase(Locale.FRANCE)}"

    val merged = LinkedHashMap<String, OfficialRace>()
    for (loc in localRaces) {
        merged[keyOf(loc).ifBlank { loc.id }] = loc
    }
    for (rem in remoteRaces) {
        val k = keyOf(rem).ifBlank { rem.id }
        val existing = merged[k]
        if (existing == null) {
            merged[k] = rem
        } else {
            merged[k] = existing.copy(
                name = existing.name.ifBlank { rem.name },
                dateLabel = existing.dateLabel.ifBlank { rem.dateLabel },
                bibNumber = existing.bibNumber.ifBlank { rem.bibNumber },
                categoryRank = existing.categoryRank.ifBlank { rem.categoryRank },
                distanceLabel = existing.distanceLabel.ifBlank { rem.distanceLabel },
                location = existing.location.ifBlank { rem.location },
                targetTime = existing.targetTime.ifBlank { rem.targetTime },
                notes = existing.notes.ifBlank { rem.notes },
                bibPhotoPath = existing.bibPhotoPath ?: rem.bibPhotoPath,
                medalPhotoPath = existing.medalPhotoPath ?: rem.medalPhotoPath
            )
        }
    }
    return merged.values.toList()
}
