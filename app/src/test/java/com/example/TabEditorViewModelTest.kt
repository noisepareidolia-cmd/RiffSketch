package com.example

import com.example.audio.AudioPlaybackController
import com.example.audio.AudioPlaybackSnapshot
import com.example.data.RiffJsonSerializer
import com.example.data.RiffStorageRepository
import com.example.model.AppLanguage
import com.example.model.BarGridMode
import com.example.model.BaseDuration
import com.example.model.GuitarTuning
import com.example.model.LoadedRiffData
import com.example.model.NoteDuration
import com.example.model.SavedRiffSummary
import com.example.model.TabEditorUiState
import com.example.model.TabNote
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
    fun `initial state defaults to Ukrainian, 4 empty unclosed bars, and Drop A exists`() {
        val vm = RiffViewModel()
        val state = vm.uiState.value
        assertEquals(AppLanguage.UK, state.language)
        assertEquals(4, state.bars.size)
        state.bars.forEach { bar ->
            assertTrue(bar.isUnderfull)
            assertFalse(bar.isClosed)
            assertEquals(0, bar.totalTicks)
            assertEquals(4, bar.events.size)
            assertTrue(bar.events.none { it.shouldDrawRest })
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
    fun `bar calculator counts only entered notes and explicit rests, tracks underfull, fill rests, overfull, and trim`() {
        val vm = RiffViewModel()
        assertEquals(0, vm.uiState.value.bars[0].totalTicks)

        // Entering a half note in an empty 4/4 bar counts 48/96 (NOT overfull!)
        vm.selectDuration(BaseDuration.HALF)
        vm.enterFretDigit(5, nowMs = 1000L)
        var bar0 = vm.uiState.value.bars[0]
        assertEquals(48, bar0.totalTicks)
        assertTrue(bar0.isUnderfull)
        assertFalse(bar0.isOverfull)

        // Switching that note to 1/8 counts 12/96 (missing 7/8 = 84 ticks)
        vm.selectDuration(BaseDuration.EIGHTH)
        bar0 = vm.uiState.value.bars[0]
        assertEquals(12, bar0.totalTicks)
        assertTrue(bar0.isUnderfull)
        assertEquals("7/8", com.example.model.formatTicksAsFraction(bar0.targetTicks - bar0.totalTicks))
        assertTrue(bar0.events.none { it.shouldDrawRest })

        // Pressing Close Bar adds explicit visible rests for missing 84 ticks (1/2 + 1/4 + 1/8)
        vm.fillBarWithRests(0)
        bar0 = vm.uiState.value.bars[0]
        assertTrue(bar0.isClosed)
        assertEquals(96, bar0.totalTicks)
        assertFalse(bar0.events[0].shouldDrawRest)
        assertTrue(bar0.events.drop(1).all { it.shouldDrawRest })

        // Changing slot 0 from 1/8 to 1/2 makes bar overfull (132/96), and trim brings it back to closed (96/96)
        vm.selectCell(barIndex = 0, eventIndex = 0, stringIndex = 5)
        vm.selectDuration(BaseDuration.HALF)
        assertTrue(vm.uiState.value.bars[0].isOverfull)

        vm.trimBarToMeter(0)
        assertTrue(vm.uiState.value.bars[0].isClosed)
        assertEquals(96, vm.uiState.value.bars[0].totalTicks)

        // Check missing fraction formatting helper
        assertEquals("3/4", com.example.model.formatTicksAsFraction(72))
        assertEquals("5/8", com.example.model.formatTicksAsFraction(60))
        assertEquals("3/8", com.example.model.formatTicksAsFraction(36))
        assertEquals("7/16", com.example.model.formatTicksAsFraction(42))
    }

    @Test
    fun `triplet grid mode and triplet note toggle work cleanly`() {
        val vm = RiffViewModel()
        vm.setBarGridMode(0, BarGridMode.TRIPLET_EIGHTH)
        var bar0 = vm.uiState.value.bars[0]
        assertEquals(BarGridMode.TRIPLET_EIGHTH, bar0.gridMode)
        assertEquals(12, bar0.events.size)
        assertTrue(bar0.events.all { it.duration.isTriplet })
        assertEquals(0, bar0.totalTicks)
        assertTrue(vm.uiState.value.activeDuration.isTriplet)

        vm.fillBarWithRests(0)
        bar0 = vm.uiState.value.bars[0]
        assertTrue(bar0.isClosed)
        assertEquals(96, bar0.totalTicks)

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
    fun `adding or removing slots preserves chosen time signature and tracks meter accurately`() {
        val vm = RiffViewModel()
        assertEquals(TimeSignature.FOUR_FOUR, vm.uiState.value.bars[0].timeSignature)

        // Fill 4 quarter notes -> 96/96 closed
        for (i in 0 until 4) {
            vm.enterFretDigit(5, nowMs = 1000L + i * 1500L)
            if (i < 3) vm.moveCursorHorizontal(1)
        }
        assertTrue(vm.uiState.value.bars[0].isClosed)

        // Adding a 5th note slot keeps 4/4 time signature until filled or trimmed
        vm.insertEventSlotAfterCursor()
        vm.enterFretDigit(7, nowMs = 8000L)
        var bar0 = vm.uiState.value.bars[0]
        assertEquals(TimeSignature.FOUR_FOUR, bar0.timeSignature)
        assertEquals(120, bar0.totalTicks)
        assertTrue(bar0.isOverfull)

        // Removing the 5th slot returns to 4/4 closed
        vm.removeCurrentEventSlot()
        bar0 = vm.uiState.value.bars[0]
        assertEquals(TimeSignature.FOUR_FOUR, bar0.timeSignature)
        assertTrue(bar0.isClosed)
        assertEquals(96, bar0.totalTicks)
    }

    @Test
    fun `serializer preserves tuning, bpm, custom time signatures, triplets, and techniques`() {
        val vm = RiffViewModel()
        vm.setBpm(175)
        vm.setTuning(GuitarTuning.DROP_A)
        vm.setBarTimeSignature(0, TimeSignature(5, 4))
        vm.insertEventSlotAfterCursor()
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

    @Test
    fun `selecting, copying, and pasting notes works both into rests and auto-expands bar when inserting`() {
        val vm = RiffViewModel()

        // Enter notes on slots 0 (fret 5 + PM) and 1 (fret 7)
        vm.selectCell(barIndex = 0, eventIndex = 0, stringIndex = 5)
        vm.enterFretDigit(5, nowMs = 1000L)
        vm.toggleTechnique(TechniqueType.PALM_MUTE)

        vm.selectCell(barIndex = 0, eventIndex = 1, stringIndex = 5)
        vm.enterFretDigit(7, nowMs = 2000L)

        // Select range from slot 0 to slot 1 via toggleSelectionMode + selectCell
        vm.selectCell(barIndex = 0, eventIndex = 0, stringIndex = 5)
        vm.toggleSelectionMode()
        assertTrue(vm.uiState.value.isSelecting)
        assertEquals(1, vm.uiState.value.selectionRange?.count)

        vm.moveCursorHorizontal(1)
        assertEquals(0, vm.uiState.value.selectionRange?.minIndex)
        assertEquals(1, vm.uiState.value.selectionRange?.maxIndex)
        assertEquals(2, vm.uiState.value.selectionRange?.count)

        var copiedCallbackCount = 0
        vm.copySelectedNotes { copiedCallbackCount = it }
        assertEquals(2, copiedCallbackCount)
        assertFalse(vm.uiState.value.isSelecting)
        assertNull(vm.uiState.value.selectionRange)
        assertEquals(2, vm.uiState.value.clipboardEvents.size)

        // Paste onto empty rest slots 2..3 -> fills rests in-place and bar stays 4/4 closed
        vm.selectCell(barIndex = 0, eventIndex = 2, stringIndex = 5)
        var pastedCallbackCount = 0
        vm.pasteCopiedNotes { pastedCallbackCount = it }
        assertEquals(2, pastedCallbackCount)
        var bar0 = vm.uiState.value.bars[0]
        assertEquals(4, bar0.events.size)
        assertEquals(TimeSignature.FOUR_FOUR, bar0.timeSignature)
        assertTrue(bar0.isClosed)
        assertEquals(5, bar0.events[2].notes[5]?.fret)
        assertTrue(bar0.events[2].notes[5]?.palmMute == true)
        assertEquals(7, bar0.events[3].notes[5]?.fret)

        // Paste again after slot 3 -> inserts 2 slots after cursor (bar stays 4/4, marked overfull)
        vm.pasteCopiedNotes { pastedCallbackCount = it }
        bar0 = vm.uiState.value.bars[0]
        assertEquals(6, bar0.events.size)
        assertEquals(TimeSignature.FOUR_FOUR, bar0.timeSignature)
        assertTrue(bar0.isOverfull)
        assertEquals(144, bar0.totalTicks)
        assertEquals(5, bar0.events[4].notes[5]?.fret)
        assertEquals(7, bar0.events[5].notes[5]?.fret)
    }

    @Test
    fun `long-press selection starts range and extending via selectCell stays within bar`() {
        val vm = RiffViewModel()
        vm.startSelectionAtCell(barIndex = 0, eventIndex = 1, stringIndex = 4)
        assertTrue(vm.uiState.value.isSelecting)
        assertEquals(1, vm.uiState.value.selectionRange?.minIndex)
        assertEquals(1, vm.uiState.value.selectionRange?.maxIndex)

        vm.selectCell(barIndex = 0, eventIndex = 3, stringIndex = 4)
        assertEquals(1, vm.uiState.value.selectionRange?.minIndex)
        assertEquals(3, vm.uiState.value.selectionRange?.maxIndex)
        assertEquals(3, vm.uiState.value.selectionRange?.count)
    }

    @Test
    fun `makeCurrentEventRest clears chord notes while keeping beat duration`() {
        val vm = RiffViewModel()
        vm.selectCell(barIndex = 0, eventIndex = 0, stringIndex = 5)
        vm.enterFretDigit(3, nowMs = 1000L)
        vm.selectCell(barIndex = 0, eventIndex = 0, stringIndex = 4)
        vm.enterFretDigit(5, nowMs = 1500L)
        vm.selectDuration(BaseDuration.EIGHTH)

        assertFalse(vm.uiState.value.bars[0].events[0].isRest)
        assertFalse(vm.uiState.value.bars[0].events[0].shouldDrawRest)
        vm.makeCurrentEventRest()
        var ev = vm.uiState.value.bars[0].events[0]
        assertTrue(ev.isRest)
        assertTrue(ev.shouldDrawRest)
        assertEquals(BaseDuration.EIGHTH, ev.duration.base)

        val json = RiffJsonSerializer.encode(vm.uiState.value)
        val decoded = RiffJsonSerializer.decode(json)!!
        assertTrue(decoded.bars[0].events[0].shouldDrawRest)

        // Toggling Rest again removes the rest symbol back to blank slot
        vm.makeCurrentEventRest()
        ev = vm.uiState.value.bars[0].events[0]
        assertTrue(ev.isRest)
        assertFalse(ev.shouldDrawRest)
    }

    @Test
    fun `8-string standard tuning expands string bounds to 8 strings and serializes cleanly`() {
        assertEquals(listOf("e", "B", "G", "D", "A", "E", "B", "F#"), GuitarTuning.STANDARD_8.stringLabels)
        assertEquals(8, GuitarTuning.STANDARD_8.stringCount)
        assertEquals(30, GuitarTuning.STANDARD_8.openMidiNotes[7]) // Low F#1

        val vm = RiffViewModel()
        vm.setTuning(GuitarTuning.STANDARD_8)
        vm.selectCell(barIndex = 0, eventIndex = 0, stringIndex = 7)
        assertEquals(7, vm.uiState.value.cursor.stringIndex)

        vm.enterFretDigit(2, nowMs = 1000L)
        assertEquals(2, vm.uiState.value.bars[0].events[0].notes[7]?.fret)

        val json = RiffJsonSerializer.encode(vm.uiState.value)
        val decoded = RiffJsonSerializer.decode(json)!!
        assertEquals(GuitarTuning.STANDARD_8, decoded.tuning)
        assertEquals(2, decoded.bars[0].events[0].notes[7]?.fret)

        // Switching back to 6-string tuning clamps cursor stringIndex safely
        vm.setTuning(GuitarTuning.STANDARD_E)
        assertEquals(5, vm.uiState.value.cursor.stringIndex)

        // 8-string Drop E puts 8th string in low E1 (MIDI 28)
        assertEquals(listOf("e", "B", "G", "D", "A", "E", "B", "E"), GuitarTuning.DROP_E_8.stringLabels)
        assertEquals(8, GuitarTuning.DROP_E_8.stringCount)
        assertEquals(28, GuitarTuning.DROP_E_8.openMidiNotes[7])
        vm.setTuning(GuitarTuning.DROP_E_8)
        vm.selectCell(barIndex = 0, eventIndex = 0, stringIndex = 7)
        vm.enterFretDigit(0, nowMs = 2000L)
        val dropEJson = RiffJsonSerializer.encode(vm.uiState.value)
        val dropEDecoded = RiffJsonSerializer.decode(dropEJson)!!
        assertEquals(GuitarTuning.DROP_E_8, dropEDecoded.tuning)
        assertEquals(0, dropEDecoded.bars[0].events[0].notes[7]?.fret)
    }

    @Test
    fun `selected duration stays sticky across cursor moves and applies to newly entered notes`() {
        val vm = RiffViewModel()
        vm.selectDuration(BaseDuration.EIGHTH)
        assertEquals(BaseDuration.EIGHTH, vm.uiState.value.activeDuration.base)

        vm.enterFretDigit(5, nowMs = 1000L)
        assertEquals(BaseDuration.EIGHTH, vm.uiState.value.bars[0].events[0].duration.base)

        // Move to slot 1 (still initially quarter) -> activeDuration must remain EIGHTH
        vm.moveCursorHorizontal(1)
        assertEquals(BaseDuration.EIGHTH, vm.uiState.value.activeDuration.base)

        // Entering fret on slot 1 writes an EIGHTH note
        vm.enterFretDigit(7, nowMs = 1500L)
        assertEquals(BaseDuration.EIGHTH, vm.uiState.value.bars[0].events[1].duration.base)
        assertEquals(7, vm.uiState.value.bars[0].events[1].notes[5]?.fret)

        // Tapping another slot also keeps EIGHTH active
        vm.selectCell(barIndex = 0, eventIndex = 2, stringIndex = 5)
        assertEquals(BaseDuration.EIGHTH, vm.uiState.value.activeDuration.base)

        // Bar-level single-note delete clears the active note in that bar
        vm.selectCell(barIndex = 0, eventIndex = 1, stringIndex = 5)
        vm.clearNoteInBar(0)
        assertNull(vm.uiState.value.bars[0].events[1].notes[5])
    }

    @Test
    fun `cursor stays inside unclosed bar and appends slots until bar is closed`() {
        val vm = RiffViewModel()
        vm.selectDuration(BaseDuration.EIGHTH)

        // Advance through 4 existing slots in Bar 0, setting each to EIGHTH (total 48/96, underfull)
        for (i in 0 until 3) {
            vm.enterFretDigit(0, nowMs = 1000L + i * 1500L)
            vm.moveCursorHorizontal(1)
            vm.selectDuration(BaseDuration.EIGHTH)
        }
        vm.enterFretDigit(0, nowMs = 6000L)
        assertEquals(0, vm.uiState.value.cursor.barIndex)
        assertEquals(3, vm.uiState.value.cursor.eventIndex)
        assertTrue(vm.uiState.value.bars[0].isUnderfull)
        assertEquals(48, vm.uiState.value.bars[0].totalTicks)

        // Pressing Right at last slot of unclosed Bar 0 must NOT jump to Bar 1; it appends an EIGHTH slot in Bar 0
        for (step in 4..7) {
            vm.moveCursorHorizontal(1)
            assertEquals(0, vm.uiState.value.cursor.barIndex)
            assertEquals(step, vm.uiState.value.cursor.eventIndex)
            assertEquals(step + 1, vm.uiState.value.bars[0].events.size)
            vm.enterFretDigit(0, nowMs = 8000L + step * 1500L)
        }

        // After 8 EIGHTH notes, Bar 0 is 96/96 (closed) -> next Right moves to Bar 1 slot 0
        assertTrue(vm.uiState.value.bars[0].isClosed)
        vm.moveCursorHorizontal(1)
        assertEquals(1, vm.uiState.value.cursor.barIndex)
        assertEquals(0, vm.uiState.value.cursor.eventIndex)

        // Fill Bar 1 with 4 quarter notes then change last to HALF -> Bar 1 becomes 120/96 (overfull)
        vm.selectDuration(BaseDuration.QUARTER)
        for (i in 0 until 4) {
            vm.enterFretDigit(3, nowMs = 25000L + i * 1500L)
            if (i < 3) vm.moveCursorHorizontal(1)
        }
        assertTrue(vm.uiState.value.bars[1].isClosed)
        vm.selectDuration(BaseDuration.HALF) // Bar 1 becomes 120/96 (overfull)
        assertTrue(vm.uiState.value.bars[1].isOverfull)
        val lastEventIdx = vm.uiState.value.cursor.eventIndex
        vm.moveCursorHorizontal(1)
        assertEquals(1, vm.uiState.value.cursor.barIndex)
        assertEquals(lastEventIdx, vm.uiState.value.cursor.eventIndex)
    }

    @Test
    fun `togglePlayback starts from exact cursor barIndex and eventIndex and stops cleanly`() {
        val fakeAudio = FakeAudioPlaybackController()
        val vm = RiffViewModel(audioEngine = fakeAudio)

        // Place cursor at Bar 2 (index 2), slot 3 (index 3) and toggle Play -> starts at (2, 3)
        vm.selectCell(barIndex = 2, eventIndex = 3, stringIndex = 4)
        vm.togglePlayback()
        assertTrue(vm.uiState.value.isPlaying)
        assertEquals(2, fakeAudio.startedBarIndex)
        assertEquals(3, fakeAudio.startedEventIndex)
        assertEquals(2, vm.uiState.value.playingBarIndex)
        assertEquals(3, vm.uiState.value.playingEventIndex)

        // Second toggle stops playback
        vm.togglePlayback()
        assertFalse(vm.uiState.value.isPlaying)
        assertEquals(-1, vm.uiState.value.playingBarIndex)
        assertEquals(-1, vm.uiState.value.playingEventIndex)
        assertTrue(fakeAudio.stoppedCount >= 1)

        // Move cursor to Bar 1, slot 2 -> next togglePlayback starts from (1, 2)
        vm.selectCell(barIndex = 1, eventIndex = 2, stringIndex = 5)
        vm.togglePlayback()
        assertTrue(vm.uiState.value.isPlaying)
        assertEquals(1, fakeAudio.startedBarIndex)
        assertEquals(2, fakeAudio.startedEventIndex)
    }
}

private class FakeAudioPlaybackController : AudioPlaybackController {
    var startedBarIndex: Int = -1
    var startedEventIndex: Int = -1
    var stoppedCount: Int = 0
    private var callback: ((Int, Int) -> Unit)? = null

    override fun updateSnapshot(newSnapshot: AudioPlaybackSnapshot) {}

    override fun previewNote(stringIndex: Int, note: TabNote, duration: NoteDuration) {}

    override fun start(
        startBarIndex: Int,
        startEventIndex: Int,
        onEventChanged: (barIndex: Int, eventIndex: Int) -> Unit
    ) {
        startedBarIndex = startBarIndex
        startedEventIndex = startEventIndex
        callback = onEventChanged
        onEventChanged(startBarIndex, startEventIndex)
    }

    override fun stop() {
        stoppedCount++
        callback?.invoke(-1, -1)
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
