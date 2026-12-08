package com.example

import com.example.data.RiffJsonSerializer
import com.example.data.RiffStorageRepository
import com.example.model.AppLanguage
import com.example.model.BarGridMode
import com.example.model.BaseDuration
import com.example.model.GuitarTuning
import com.example.model.LoadedRiffData
import com.example.model.SavedRiffSummary
import com.example.model.TabEditorUiState
import com.example.model.TechniqueType
import com.example.model.TimeSignature
import com.example.viewmodel.RiffViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TabEditorViewModelTest {

    @Test
    fun `initial state defaults to Ukrainian, 4 closed bars, and Drop A exists`() {
        val vm = RiffViewModel()
        val state = vm.uiState.value
        assertEquals(AppLanguage.UK, state.language)
        assertEquals(4, state.bars.size)
        state.bars.forEach { bar ->
            assertTrue(bar.isClosed)
            assertEquals(TimeSignature.FOUR_FOUR.totalTicks, bar.totalTicks)
        }
        assertEquals(listOf("B", "F#", "D", "A", "E", "A"), GuitarTuning.DROP_A.stringLabels)

        vm.toggleLanguage()
        assertEquals(AppLanguage.EN, vm.uiState.value.language)
        vm.setLanguage(AppLanguage.UK)
        assertEquals(AppLanguage.UK, vm.uiState.value.language)
        vm.setLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.EN, vm.uiState.value.language)
    }

    @Test
    fun `entering two digits within threshold chains frets up to 24`() {
        val vm = RiffViewModel()
        vm.enterFretDigit(1, nowMs = 1000L)
        vm.enterFretDigit(2, nowMs = 1400L)
        val note12 = vm.uiState.value.bars[0].events[0].notes[5]
        assertNotNull(note12)
        assertEquals(12, note12?.fret)

        vm.enterFretDigit(5, nowMs = 2000L)
        vm.enterFretDigit(7, nowMs = 2300L)
        val note7 = vm.uiState.value.bars[0].events[0].notes[5]
        assertEquals(7, note7?.fret)
    }

    @Test
    fun `bar calculator tracks underfull, overfull, fill rests, and trim`() {
        val vm = RiffViewModel()
        vm.selectDuration(BaseDuration.EIGHTH)
        assertTrue(vm.uiState.value.bars[0].isUnderfull)
        assertEquals(84, vm.uiState.value.bars[0].totalTicks)

        vm.fillBarWithRests(0)
        assertTrue(vm.uiState.value.bars[0].isClosed)
        assertEquals(96, vm.uiState.value.bars[0].totalTicks)

        vm.selectDuration(BaseDuration.HALF)
        assertTrue(vm.uiState.value.bars[0].isOverfull)

        vm.trimBarToMeter(0)
        assertTrue(vm.uiState.value.bars[0].isClosed)
    }

    @Test
    fun `triplet grid mode and triplet note toggle work cleanly`() {
        val vm = RiffViewModel()
        vm.setBarGridMode(0, BarGridMode.TRIPLET_EIGHTH)
        val bar0 = vm.uiState.value.bars[0]
        assertEquals(BarGridMode.TRIPLET_EIGHTH, bar0.gridMode)
        assertEquals(12, bar0.events.size)
        assertTrue(bar0.events.all { it.duration.isTriplet })
        assertTrue(bar0.isClosed)
        assertTrue(vm.uiState.value.activeDuration.isTriplet)

        // Toggling triplet from WHOLE automatically picks EIGHTH triplet
        vm.selectDuration(BaseDuration.WHOLE)
        vm.toggleTriplet()
        assertTrue(vm.uiState.value.activeDuration.isTriplet)
        assertFalse(vm.uiState.value.activeDuration.isDotted)
    }

    @Test
    fun `all 11 techniques toggle cleanly and slots or bars can be added`() {
        val vm = RiffViewModel()
        vm.enterFretDigit(5, nowMs = 1000L)
        for (tech in TechniqueType.entries) {
            vm.toggleTechnique(tech)
            val note = vm.uiState.value.bars[0].events[0].notes[5]!!
            assertTrue("Technique ${tech.name} should be active", note.hasTechnique(tech))
        }

        vm.insertEventSlotAfterCursor()
        assertEquals(5, vm.uiState.value.bars[0].events.size)

        vm.addBar()
        assertEquals(5, vm.uiState.value.bars.size)
    }

    @Test
    fun `bpm slider range is clamped between 50 and 300`() {
        val vm = RiffViewModel()
        vm.setBpm(25)
        assertEquals(50, vm.uiState.value.bpm)

        vm.setBpm(280)
        assertEquals(280, vm.uiState.value.bpm)

        vm.setBpm(450)
        assertEquals(300, vm.uiState.value.bpm)
    }

    @Test
    fun `adding or removing slots automatically updates time signature without turning overfull`() {
        val vm = RiffViewModel()
        assertEquals(TimeSignature.FOUR_FOUR, vm.uiState.value.bars[0].timeSignature)

        // Add a 1/4 slot -> 5/4 closed
        vm.insertEventSlotAfterCursor()
        var bar0 = vm.uiState.value.bars[0]
        assertEquals(TimeSignature(5, 4), bar0.timeSignature)
        assertTrue(bar0.isClosed)
        assertFalse(bar0.isOverfull)

        // Add another 1/4 slot -> 6/4 closed
        vm.insertEventSlotAfterCursor()
        bar0 = vm.uiState.value.bars[0]
        assertEquals(TimeSignature(6, 4), bar0.timeSignature)
        assertTrue(bar0.isClosed)

        // Remove 2 slots -> back to 4/4 closed
        vm.removeCurrentEventSlot()
        vm.removeCurrentEventSlot()
        bar0 = vm.uiState.value.bars[0]
        assertEquals(TimeSignature.FOUR_FOUR, bar0.timeSignature)
        assertTrue(bar0.isClosed)

        // Add a 1/8 slot -> 9/8 closed
        vm.selectDuration(BaseDuration.EIGHTH) // bar0 now 84/96 (underfull)
        vm.fillBarWithRests(0) // back to 96/96
        vm.insertEventSlotAfterCursor()
        bar0 = vm.uiState.value.bars[0]
        assertEquals(TimeSignature(9, 8), bar0.timeSignature)
        assertTrue(bar0.isClosed)
    }

    @Test
    fun `serializer preserves tuning, bpm, custom time signatures, triplets, and techniques`() {
        val vm = RiffViewModel()
        vm.setBpm(175)
        vm.setTuning(GuitarTuning.DROP_A)
        vm.insertEventSlotAfterCursor() // 5/4
        vm.toggleTriplet()
        vm.enterFretDigit(7, nowMs = 1000L)
        vm.toggleTechnique(TechniqueType.HAMMER_PULL)
        vm.toggleTechnique(TechniqueType.PALM_MUTE)

        val json = RiffJsonSerializer.encode(vm.uiState.value, includeActiveMeta = true)
        val decoded = RiffJsonSerializer.decode(json, entityId = 42L, entityTitle = "Drop A Riff")
        assertNotNull(decoded)
        decoded!!
        assertEquals(42L, decoded.id)
        assertEquals("Drop A Riff", decoded.title)
        assertEquals(175, decoded.bpm)
        assertEquals(GuitarTuning.DROP_A, decoded.tuning)
        assertEquals(TimeSignature(5, 4), decoded.bars[0].timeSignature)
        val savedNote = decoded.bars[0].events[1].notes[5]
        assertNotNull(savedNote)
        assertEquals(7, savedNote?.fret)
        assertTrue(savedNote?.hammerPull == true)
        assertTrue(savedNote?.palmMute == true)
        assertTrue(decoded.bars[0].events[1].duration.isTriplet)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `saving, creating new, loading, and deleting riffs persists full state`() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        try {
            val fakeRepo = FakeRiffStorageRepository()
            val vm = RiffViewModel(fakeRepo)

            vm.setBpm(210)
            vm.setTuning(GuitarTuning.DROP_A)
            vm.enterFretDigit(5, nowMs = 1000L)
            vm.toggleTechnique(TechniqueType.BEND)

            vm.saveCurrentRiff("Heavy Riff", saveAsNew = true)
            assertEquals(1, vm.uiState.value.savedRiffs.size)
            val savedId = vm.uiState.value.activeRiffId!!
            assertEquals("Heavy Riff", vm.uiState.value.activeRiffTitle)

            // Reset to a fresh empty riff
            vm.createNewEmptyRiff()
            assertNull(vm.uiState.value.activeRiffId)
            assertNull(vm.uiState.value.bars[0].events[0].notes[5])

            // Load the saved riff back
            vm.loadSavedRiff(savedId)
            assertEquals(savedId, vm.uiState.value.activeRiffId)
            assertEquals("Heavy Riff", vm.uiState.value.activeRiffTitle)
            assertEquals(210, vm.uiState.value.bpm)
            assertEquals(GuitarTuning.DROP_A, vm.uiState.value.tuning)
            val loadedNote = vm.uiState.value.bars[0].events[0].notes[5]
            assertEquals(5, loadedNote?.fret)
            assertTrue(loadedNote?.bend == true)

            // Delete saved riff
            vm.deleteSavedRiff(savedId)
            assertTrue(vm.uiState.value.savedRiffs.isEmpty())
            assertNull(vm.uiState.value.activeRiffId)
        } finally {
            Dispatchers.resetMain()
        }
    }
}

private class FakeRiffStorageRepository : RiffStorageRepository {
    private var nextId = 1L
    private val stored = linkedMapOf<Long, Pair<SavedRiffSummary, String>>()
    private val _flow = MutableStateFlow<List<SavedRiffSummary>>(emptyList())
    private var draftJson: String? = null

    override val savedRiffs: Flow<List<SavedRiffSummary>> = _flow

    override suspend fun saveRiff(existingId: Long?, title: String, state: TabEditorUiState): Long {
        val id = existingId ?: nextId++
        val summary = SavedRiffSummary(
            id = id,
            title = title,
            bpm = state.bpm,
            tuning = state.tuning,
            barsCount = state.bars.size,
            updatedAtMs = System.currentTimeMillis()
        )
        stored[id] = summary to RiffJsonSerializer.encode(state)
        _flow.value = stored.values.map { it.first }.reversed()
        return id
    }

    override suspend fun loadRiff(id: Long): LoadedRiffData? {
        val pair = stored[id] ?: return null
        return RiffJsonSerializer.decode(pair.second, pair.first.id, pair.first.title)
    }

    override suspend fun deleteRiff(id: Long) {
        stored.remove(id)
        _flow.value = stored.values.map { it.first }.reversed()
    }

    override suspend fun saveDraft(state: TabEditorUiState) {
        draftJson = RiffJsonSerializer.encode(state, includeActiveMeta = true)
    }

    override suspend fun loadDraft(): LoadedRiffData? {
        return draftJson?.let { RiffJsonSerializer.decode(it) }
    }
}
