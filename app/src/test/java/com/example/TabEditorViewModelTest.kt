package com.example

import com.example.model.AppLanguage
import com.example.model.BarGridMode
import com.example.model.BaseDuration
import com.example.model.GuitarTuning
import com.example.model.TechniqueType
import com.example.model.TimeSignature
import com.example.viewmodel.RiffViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
}
