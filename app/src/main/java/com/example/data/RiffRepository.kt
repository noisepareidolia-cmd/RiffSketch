package com.example.data

import com.example.model.GuitarTuning
import com.example.model.LoadedRiffData
import com.example.model.SavedRiffSummary
import com.example.model.TabEditorUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface RiffStorageRepository {
    val savedRiffs: Flow<List<SavedRiffSummary>>
    suspend fun saveRiff(existingId: Long?, title: String, state: TabEditorUiState): Long
    suspend fun loadRiff(id: Long): LoadedRiffData?
    suspend fun deleteRiff(id: Long)
    suspend fun saveDraft(state: TabEditorUiState)
    suspend fun loadDraft(): LoadedRiffData?
}

class RoomRiffRepository(
    private val dao: SavedRiffDao
) : RiffStorageRepository {

    override val savedRiffs: Flow<List<SavedRiffSummary>> = dao.observeSavedRiffs().map { list ->
        list.map { entity ->
            SavedRiffSummary(
                id = entity.id,
                title = entity.title,
                bpm = entity.bpm,
                tuning = GuitarTuning.entries.firstOrNull { it.name == entity.tuningName }
                    ?: GuitarTuning.STANDARD_E,
                barsCount = entity.barsCount,
                updatedAtMs = entity.updatedAtMs
            )
        }
    }

    override suspend fun saveRiff(existingId: Long?, title: String, state: TabEditorUiState): Long =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.trim().ifEmpty { "Riff" }
            val json = RiffJsonSerializer.encode(state, includeActiveMeta = false)
            val entity = SavedRiffEntity(
                id = existingId ?: 0L,
                title = cleanTitle,
                bpm = state.bpm,
                tuningName = state.tuning.name,
                barsCount = state.bars.size,
                payloadJson = json,
                isDraft = false,
                updatedAtMs = System.currentTimeMillis()
            )
            dao.upsert(entity)
        }

    override suspend fun loadRiff(id: Long): LoadedRiffData? = withContext(Dispatchers.IO) {
        val entity = dao.getById(id) ?: return@withContext null
        RiffJsonSerializer.decode(
            json = entity.payloadJson,
            entityId = entity.id,
            entityTitle = entity.title
        )
    }

    override suspend fun deleteRiff(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    override suspend fun saveDraft(state: TabEditorUiState) = withContext(Dispatchers.IO) {
        val existingDraft = dao.getDraft()
        val json = RiffJsonSerializer.encode(state, includeActiveMeta = true)
        val draftEntity = SavedRiffEntity(
            id = existingDraft?.id ?: 0L,
            title = state.activeRiffTitle ?: "__draft__",
            bpm = state.bpm,
            tuningName = state.tuning.name,
            barsCount = state.bars.size,
            payloadJson = json,
            isDraft = true,
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsert(draftEntity)
        Unit
    }

    override suspend fun loadDraft(): LoadedRiffData? = withContext(Dispatchers.IO) {
        val draft = dao.getDraft() ?: return@withContext null
        RiffJsonSerializer.decode(json = draft.payloadJson)
    }
}
