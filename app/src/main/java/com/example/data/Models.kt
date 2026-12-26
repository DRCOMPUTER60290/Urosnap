package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class EntrySource(val labelFr: String) {
    MANUAL("Saisie manuelle"),
    AI_SCAN("Scan photo IA"),
    DEMO("Démonstration")
}

enum class ScanDocumentType(val labelFr: String, val hintFr: String) {
    VOIDING_SHEET("Fiche mictionnelle", "Tableau imprimé ou formulaire médical"),
    HANDWRITTEN_DIARY("Catalogue manuscrit", "Cahier ou notes écrites à la main"),
    GRADUATED_BAG("Poche graduée", "Poche de recueil urinaire avec graduations"),
    GRADUATED_CUP("Récipient gradué", "Verre doseur ou bocal de mesure"),
    BLADDER_SCANNER("Bladder scanner", "Écran d’échographe vésical / RPM"),
    PVR_REPORT("Relevé RPM", "Ticket ou compte rendu de résidu"),
    MULTI_MEASURE("Document multi-lignes", "Feuille contenant plusieurs mesures")
}

/**
 * Local Room entity for a single voiding / hydration / PVR observation.
 * Nullable numeric fields strictly distinguish missing ("—") from measured zero (0).
 */
@Entity(tableName = "voiding_entries")
data class VoidingEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val fluidIntakeMl: Int? = null,
    val drinkTypeEncrypted: String? = null,
    val voidedVolumeMl: Int? = null,
    val pvrMl: Int? = null,
    val catheterVolumeMl: Int? = null,
    val urgency: Boolean? = null,
    val leak: Boolean? = null,
    val painScore: Int? = null,
    val notesEncrypted: String? = null,
    val source: String = EntrySource.MANUAL.name,
    val hasUncertainty: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Decrypted domain model exposed to ViewModels and UI.
 */
data class VoidingEntry(
    val id: Long = 0,
    val timestampMillis: Long,
    val fluidIntakeMl: Int? = null,
    val drinkType: String? = null,
    val voidedVolumeMl: Int? = null,
    val pvrMl: Int? = null,
    val catheterVolumeMl: Int? = null,
    val urgency: Boolean? = null,
    val leak: Boolean? = null,
    val painScore: Int? = null,
    val notes: String? = null,
    val source: EntrySource = EntrySource.MANUAL,
    val hasUncertainty: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun hasAnyVoidingEvent(): Boolean =
        voidedVolumeMl != null || urgency == true || leak == true || catheterVolumeMl != null
}

enum class ReminderType(val labelFr: String, val defaultMessage: String) {
    VOIDING("Enregistrer une miction", "Pensez à noter votre dernière miction dans Urosnap."),
    MEASUREMENT("Saisir une mesure", "N’oubliez pas de saisir votre mesure (volume, RPM ou boisson)."),
    CATHETER("Sondage programmé", "Rappel selon l’horaire que vous avez renseigné pour votre sondage."),
    DIARY("Compléter le catalogue", "Prenez un instant pour compléter votre catalogue mictionnel du jour."),
    APPOINTMENT("Préparer un rapport PDF", "Pensez à générer votre rapport PDF avant votre rendez-vous médical.")
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String = ReminderType.VOIDING.name,
    val label: String,
    val message: String,
    val hour: Int,
    val minute: Int,
    /** Comma-separated Calendar day-of-week ints (1=Sun..7=Sat). Empty means every day. */
    val daysOfWeekCsv: String = "",
    val enabled: Boolean = true
)

data class ReminderRule(
    val id: Long = 0,
    val type: ReminderType = ReminderType.VOIDING,
    val label: String,
    val message: String,
    val hour: Int,
    val minute: Int,
    val daysOfWeek: Set<Int> = emptySet(),
    val enabled: Boolean = true
)

fun ReminderEntity.toDomain(): ReminderRule = ReminderRule(
    id = id,
    type = runCatching { ReminderType.valueOf(type) }.getOrDefault(ReminderType.VOIDING),
    label = label,
    message = message,
    hour = hour.coerceIn(0, 23),
    minute = minute.coerceIn(0, 59),
    daysOfWeek = daysOfWeekCsv.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet(),
    enabled = enabled
)

fun ReminderRule.toEntity(): ReminderEntity = ReminderEntity(
    id = id,
    type = type.name,
    label = label,
    message = message,
    hour = hour.coerceIn(0, 23),
    minute = minute.coerceIn(0, 59),
    daysOfWeekCsv = daysOfWeek.sorted().joinToString(","),
    enabled = enabled
)
