package com.example.data

import com.example.security.CryptoHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MictionRepository(
    private val dao: UrosnapDao,
    private val prefs: PreferencesRepository
) {
    val entries: Flow<List<VoidingEntry>> = dao.observeAllEntries().map { list ->
        list.map { it.toDomain() }
    }

    val reminders: Flow<List<ReminderRule>> = dao.observeAllReminders().map { list ->
        list.map { it.toDomain() }
    }

    val userPreferences: Flow<UserPreferences> = prefs.preferences

    suspend fun seedDemoDataIfFirstLaunch(alreadySeeded: Boolean) {
        if (!alreadySeeded && dao.countAllEntries() == 0) {
            val demo = DemoDataProvider.generateDemoEntries()
            dao.insertEntries(demo.map { it.toEntity() })
            prefs.markDemoSeeded()
        }
    }

    suspend fun insertEntry(entry: VoidingEntry): Long = dao.insertEntry(entry.toEntity())

    suspend fun insertEntries(entries: List<VoidingEntry>): List<Long> =
        dao.insertEntries(entries.map { it.toEntity() })

    suspend fun updateEntry(entry: VoidingEntry) {
        dao.updateEntry(entry.copy(updatedAtMillis = System.currentTimeMillis()).toEntity())
    }

    suspend fun deleteEntry(id: Long) = dao.deleteEntryById(id)

    suspend fun deleteDemoEntries() {
        dao.deleteBySource(EntrySource.DEMO.name)
    }

    suspend fun insertReminder(reminder: ReminderRule): Long = dao.insertReminder(reminder.toEntity())

    suspend fun updateReminder(reminder: ReminderRule) = dao.updateReminder(reminder.toEntity())

    suspend fun deleteReminder(id: Long) = dao.deleteReminderById(id)

    suspend fun getReminderById(id: Long): ReminderRule? = dao.getReminderById(id)?.toDomain()

    suspend fun wipeAllPersonalData() {
        dao.deleteAllEntries()
        dao.deleteAllReminders()
        prefs.clearAllPersonalData()
    }

    private fun VoidingEntryEntity.toDomain(): VoidingEntry = VoidingEntry(
        id = id,
        timestampMillis = timestampMillis,
        fluidIntakeMl = fluidIntakeMl,
        drinkType = CryptoHelper.decrypt(drinkTypeEncrypted),
        voidedVolumeMl = voidedVolumeMl,
        pvrMl = pvrMl,
        catheterVolumeMl = catheterVolumeMl,
        urgency = urgency,
        leak = leak,
        painScore = painScore,
        notes = CryptoHelper.decrypt(notesEncrypted),
        source = runCatching { EntrySource.valueOf(source) }.getOrDefault(EntrySource.MANUAL),
        hasUncertainty = hasUncertainty,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )

    private fun VoidingEntry.toEntity(): VoidingEntryEntity = VoidingEntryEntity(
        id = id,
        timestampMillis = timestampMillis,
        fluidIntakeMl = fluidIntakeMl,
        drinkTypeEncrypted = CryptoHelper.encrypt(drinkType?.trim()?.takeIf { it.isNotEmpty() }),
        voidedVolumeMl = voidedVolumeMl,
        pvrMl = pvrMl,
        catheterVolumeMl = catheterVolumeMl,
        urgency = urgency,
        leak = leak,
        painScore = painScore,
        notesEncrypted = CryptoHelper.encrypt(notes?.trim()?.takeIf { it.isNotEmpty() }),
        source = source.name,
        hasUncertainty = hasUncertainty,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}
