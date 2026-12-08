package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.audio.AudioPlaybackSnapshot
import com.example.audio.GuitarAudioEngine
import com.example.model.AppLanguage
import com.example.model.BarGridMode
import com.example.model.BaseDuration
import com.example.model.GuitarTuning
import com.example.model.KnobState
import com.example.model.NoteDuration
import com.example.model.TabBar
import com.example.model.TabCursor
import com.example.model.TabEditorUiState
import com.example.model.TabEvent
import com.example.model.TabNote
import com.example.model.TechniqueType
import com.example.model.TimeSignature
import com.example.model.supportsTriplet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RiffViewModel : ViewModel() {

    private val audioEngine = GuitarAudioEngine()

    private var lastDigitCursor: TabCursor? = null
    private var lastDigitTimeMs: Long = 0L

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<TabEditorUiState> = _uiState.asStateFlow()

    init {
        syncAudioSnapshot(_uiState.value)
    }

    private fun createInitialState(): TabEditorUiState {
        val initialBars = (1..4).map { id ->
            createEmptyBar(id = id, timeSignature = TimeSignature.FOUR_FOUR, gridMode = BarGridMode.STRAIGHT)
        }
        return TabEditorUiState(
            language = AppLanguage.UK,
            bpm = 120,
            clickEnabled = true,
            showTonePanel = false,
            guitarKnob = KnobState(90),
            driveKnob = KnobState(45),
            toneKnob = KnobState(72),
            clickKnob = KnobState(75),
            tuning = GuitarTuning.STANDARD_E,
            bars = initialBars,
            cursor = TabCursor(barIndex = 0, eventIndex = 0, stringIndex = 5),
            activeDuration = NoteDuration(BaseDuration.QUARTER)
        )
    }

    private fun createEmptyBar(
        id: Int,
        timeSignature: TimeSignature,
        gridMode: BarGridMode = BarGridMode.STRAIGHT
    ): TabBar {
        val targetTicks = timeSignature.totalTicks
        val events = when (gridMode) {
            BarGridMode.STRAIGHT -> {
                val beatDuration = when (timeSignature.denominator) {
                    8 -> NoteDuration(BaseDuration.EIGHTH)
                    else -> NoteDuration(BaseDuration.QUARTER)
                }
                val list = List(timeSignature.numerator) { TabEvent(duration = beatDuration) }
                if (list.sumOf { it.duration.ticks } == targetTicks) list else buildRestFill(targetTicks)
            }
            BarGridMode.TRIPLET_EIGHTH -> {
                val tripletDur = NoteDuration(BaseDuration.EIGHTH, isTriplet = true)
                val count = targetTicks / tripletDur.ticks
                val rem = targetTicks % tripletDur.ticks
                List(count) { TabEvent(duration = tripletDur) } +
                    if (rem > 0) buildRestFill(rem) else emptyList()
            }
            BarGridMode.TRIPLET_SIXTEENTH -> {
                val tripletDur = NoteDuration(BaseDuration.SIXTEENTH, isTriplet = true)
                val count = targetTicks / tripletDur.ticks
                val rem = targetTicks % tripletDur.ticks
                List(count) { TabEvent(duration = tripletDur) } +
                    if (rem > 0) buildRestFill(rem) else emptyList()
            }
        }
        return TabBar(id = id, timeSignature = timeSignature, gridMode = gridMode, events = events)
    }

    fun toggleLanguage() {
        _uiState.update { state ->
            val next = if (state.language == AppLanguage.UK) AppLanguage.EN else AppLanguage.UK
            state.copy(language = next)
        }
    }

    fun setLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun togglePlayback() {
        val currentlyPlaying = _uiState.value.isPlaying
        if (currentlyPlaying) {
            audioEngine.stop()
            _uiState.update { it.copy(isPlaying = false, playingBarIndex = -1, playingEventIndex = -1) }
        } else {
            syncAudioSnapshot(_uiState.value)
            _uiState.update { it.copy(isPlaying = true) }
            audioEngine.start { barIdx, eventIdx ->
                _uiState.update { state ->
                    if (!state.isPlaying && barIdx >= 0) state
                    else state.copy(playingBarIndex = barIdx, playingEventIndex = eventIdx)
                }
            }
        }
    }

    fun toggleTonePanel() {
        _uiState.update { it.copy(showTonePanel = !it.showTonePanel) }
    }

    fun setBpm(newBpm: Int) {
        updateAndSync { it.copy(bpm = newBpm.coerceIn(50, 300)) }
    }

    fun toggleClick() {
        updateAndSync { it.copy(clickEnabled = !it.clickEnabled) }
    }

    fun setTuning(tuning: GuitarTuning) {
        updateAndSync { it.copy(tuning = tuning) }
    }

    fun setGuitarKnob(value: Int) {
        updateAndSync { it.copy(guitarKnob = it.guitarKnob.copy(value = value.coerceIn(0, 100))) }
    }

    fun toggleGuitarMute() {
        updateAndSync { it.copy(guitarKnob = it.guitarKnob.copy(isMuted = !it.guitarKnob.isMuted)) }
    }

    fun setDriveKnob(value: Int) {
        updateAndSync { it.copy(driveKnob = it.driveKnob.copy(value = value.coerceIn(0, 100))) }
    }

    fun toggleDriveMute() {
        updateAndSync { it.copy(driveKnob = it.driveKnob.copy(isMuted = !it.driveKnob.isMuted)) }
    }

    fun setToneKnob(value: Int) {
        updateAndSync { it.copy(toneKnob = it.toneKnob.copy(value = value.coerceIn(0, 100))) }
    }

    fun toggleToneMute() {
        updateAndSync { it.copy(toneKnob = it.toneKnob.copy(isMuted = !it.toneKnob.isMuted)) }
    }

    fun setClickKnob(value: Int) {
        updateAndSync { it.copy(clickKnob = it.clickKnob.copy(value = value.coerceIn(0, 100))) }
    }

    fun toggleClickMute() {
        updateAndSync { it.copy(clickKnob = it.clickKnob.copy(isMuted = !it.clickKnob.isMuted)) }
    }

    fun selectCell(barIndex: Int, eventIndex: Int, stringIndex: Int) {
        lastDigitCursor = null
        _uiState.update { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@update state
            val safeEventIdx = eventIndex.coerceIn(0, (bar.events.size - 1).coerceAtLeast(0))
            val event = bar.events.getOrNull(safeEventIdx) ?: return@update state
            state.copy(
                cursor = TabCursor(barIndex, safeEventIdx, stringIndex.coerceIn(0, 5)),
                activeDuration = event.duration
            )
        }
    }

    fun moveCursorHorizontal(delta: Int) {
        lastDigitCursor = null
        _uiState.update { state ->
            val bars = state.bars
            if (bars.isEmpty()) return@update state
            var b = state.cursor.barIndex.coerceIn(0, bars.lastIndex)
            var e = state.cursor.eventIndex + delta
            if (delta > 0) {
                while (e >= bars[b].events.size && b < bars.lastIndex) {
                    e -= bars[b].events.size
                    b++
                }
                e = e.coerceAtMost(bars[b].events.lastIndex)
            } else if (delta < 0) {
                while (e < 0 && b > 0) {
                    b--
                    e += bars[b].events.size
                }
                e = e.coerceAtLeast(0)
            }
            val targetEvent = bars[b].events[e]
            state.copy(
                cursor = state.cursor.copy(barIndex = b, eventIndex = e),
                activeDuration = targetEvent.duration
            )
        }
    }

    fun moveCursorVertical(delta: Int) {
        lastDigitCursor = null
        _uiState.update { state ->
            val newStr = (state.cursor.stringIndex + delta).coerceIn(0, 5)
            state.copy(cursor = state.cursor.copy(stringIndex = newStr))
        }
    }

    fun enterFretDigit(digit: Int, nowMs: Long = System.currentTimeMillis()) {
        val safeDigit = digit.coerceIn(0, 9)
        var previewToPlay: Triple<Int, TabNote, NoteDuration>? = null

        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            val event = bar.events.getOrNull(cur.eventIndex) ?: return@updateAndSync state
            val existing = event.notes[cur.stringIndex]

            val canChain = lastDigitCursor == cur &&
                (nowMs - lastDigitTimeMs) <= 1100L &&
                existing != null &&
                !existing.deadNote &&
                existing.fret in 1..2 &&
                (existing.fret * 10 + safeDigit) <= 24

            val newFret = if (canChain) {
                existing!!.fret * 10 + safeDigit
            } else {
                safeDigit
            }

            val updatedNote = (existing ?: TabNote()).copy(
                fret = newFret,
                deadNote = false
            )

            lastDigitCursor = cur
            lastDigitTimeMs = nowMs

            val updatedNotes = event.notes.toMutableMap().apply {
                put(cur.stringIndex, updatedNote)
            }
            val updatedEvents = bar.events.toMutableList().apply {
                set(cur.eventIndex, event.copy(notes = updatedNotes))
            }

            previewToPlay = Triple(cur.stringIndex, updatedNote, event.duration)

            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = updatedEvents))
                }
            )
        }

        previewToPlay?.let { (strIdx, note, dur) ->
            audioEngine.previewNote(strIdx, note, dur)
        }
    }

    fun clearCurrentString() {
        lastDigitCursor = null
        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            val event = bar.events.getOrNull(cur.eventIndex) ?: return@updateAndSync state
            if (!event.notes.containsKey(cur.stringIndex)) return@updateAndSync state

            val updatedNotes = event.notes.toMutableMap().apply { remove(cur.stringIndex) }
            val updatedEvents = bar.events.toMutableList().apply {
                set(cur.eventIndex, event.copy(notes = updatedNotes))
            }
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = updatedEvents))
                }
            )
        }
    }

    fun makeCurrentEventRest() {
        lastDigitCursor = null
        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            val event = bar.events.getOrNull(cur.eventIndex) ?: return@updateAndSync state
            val updatedEvents = bar.events.toMutableList().apply {
                set(cur.eventIndex, event.copy(notes = emptyMap()))
            }
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = updatedEvents))
                }
            )
        }
    }

    fun insertEventSlotAfterCursor() {
        lastDigitCursor = null
        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            val insertIdx = (cur.eventIndex + 1).coerceIn(0, bar.events.size)
            val newSlot = TabEvent(duration = state.activeDuration)
            val updatedEvents = bar.events.toMutableList().apply {
                add(insertIdx, newSlot)
            }
            val newTotalTicks = updatedEvents.sumOf { it.duration.ticks }
            val updatedTimeSig = if (newTotalTicks > bar.targetTicks) {
                TimeSignature.fromTotalTicks(newTotalTicks, bar.timeSignature.denominator)
            } else {
                bar.timeSignature
            }
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(timeSignature = updatedTimeSig, events = updatedEvents))
                },
                cursor = cur.copy(eventIndex = insertIdx)
            )
        }
    }

    fun removeCurrentEventSlot() {
        lastDigitCursor = null
        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            if (bar.events.size <= 1) {
                val cleared = bar.events.toMutableList().apply {
                    set(0, TabEvent(duration = state.activeDuration))
                }
                val newTotalTicks = cleared.sumOf { it.duration.ticks }
                val updatedTimeSig = if (bar.isClosed || newTotalTicks > bar.targetTicks) {
                    TimeSignature.fromTotalTicks(newTotalTicks, bar.timeSignature.denominator)
                } else {
                    bar.timeSignature
                }
                return@updateAndSync state.copy(
                    bars = state.bars.toMutableList().apply {
                        set(cur.barIndex, bar.copy(timeSignature = updatedTimeSig, events = cleared))
                    }
                )
            }
            val updatedEvents = bar.events.toMutableList().apply { removeAt(cur.eventIndex) }
            val nextIdx = cur.eventIndex.coerceIn(0, updatedEvents.lastIndex)
            val newTotalTicks = updatedEvents.sumOf { it.duration.ticks }
            val updatedTimeSig = if (bar.isClosed || newTotalTicks > bar.targetTicks) {
                TimeSignature.fromTotalTicks(newTotalTicks, bar.timeSignature.denominator)
            } else {
                bar.timeSignature
            }
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(timeSignature = updatedTimeSig, events = updatedEvents))
                },
                cursor = cur.copy(eventIndex = nextIdx),
                activeDuration = updatedEvents[nextIdx].duration
            )
        }
    }

    fun toggleTechnique(type: TechniqueType) {
        var preview: Triple<Int, TabNote, NoteDuration>? = null
        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            val event = bar.events.getOrNull(cur.eventIndex) ?: return@updateAndSync state
            val currentNote = event.notes[cur.stringIndex] ?: TabNote(fret = 0)
            val updatedNote = currentNote.toggleTechnique(type)

            val updatedNotes = event.notes.toMutableMap().apply {
                put(cur.stringIndex, updatedNote)
            }
            val updatedEvents = bar.events.toMutableList().apply {
                set(cur.eventIndex, event.copy(notes = updatedNotes))
            }
            preview = Triple(cur.stringIndex, updatedNote, event.duration)

            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = updatedEvents))
                }
            )
        }
        preview?.let { (strIdx, note, dur) ->
            audioEngine.previewNote(strIdx, note, dur)
        }
    }

    fun selectDuration(base: BaseDuration) {
        val currentMod = _uiState.value.activeDuration
        val allowDot = base != BaseDuration.THIRTY_SECOND
        val allowTriplet = base.supportsTriplet
        val newDuration = NoteDuration(
            base = base,
            isDotted = currentMod.isDotted && allowDot,
            isTriplet = currentMod.isTriplet && allowTriplet && !(currentMod.isDotted && allowDot)
        )
        applyDurationToCurrentEvent(newDuration)
    }

    fun toggleDotted() {
        val cur = _uiState.value.activeDuration
        val targetBase = if (cur.base == BaseDuration.THIRTY_SECOND) BaseDuration.SIXTEENTH else cur.base
        val nextDot = !cur.isDotted
        applyDurationToCurrentEvent(
            NoteDuration(
                base = targetBase,
                isDotted = nextDot,
                isTriplet = if (nextDot) false else cur.isTriplet
            )
        )
    }

    fun toggleTriplet() {
        val cur = _uiState.value.activeDuration
        val nextTriplet = !cur.isTriplet
        val targetBase = if (cur.base.supportsTriplet) cur.base else BaseDuration.EIGHTH
        applyDurationToCurrentEvent(
            NoteDuration(
                base = targetBase,
                isDotted = if (nextTriplet) false else cur.isDotted,
                isTriplet = nextTriplet
            )
        )
    }

    private fun applyDurationToCurrentEvent(desiredDuration: NoteDuration) {
        lastDigitCursor = null
        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            val event = bar.events.getOrNull(cur.eventIndex) ?: return@updateAndSync state

            val updatedEvents = bar.events.toMutableList().apply {
                set(cur.eventIndex, event.copy(duration = desiredDuration))
            }

            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = updatedEvents))
                },
                activeDuration = desiredDuration
            )
        }
    }

    fun setBarGridMode(barIndex: Int, mode: BarGridMode) {
        lastDigitCursor = null
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            val allRests = bar.events.all { it.isRest }
            val updatedBar = if (allRests) {
                createEmptyBar(bar.id, bar.timeSignature, mode)
            } else {
                bar.copy(gridMode = mode)
            }

            val updatedBars = state.bars.toMutableList().apply { set(barIndex, updatedBar) }
            val newCursor = if (state.cursor.barIndex == barIndex) {
                state.cursor.copy(eventIndex = state.cursor.eventIndex.coerceIn(0, updatedBar.events.lastIndex))
            } else {
                state.cursor
            }
            val newActiveDuration = if (state.cursor.barIndex == barIndex) {
                when (mode) {
                    BarGridMode.TRIPLET_EIGHTH -> NoteDuration(BaseDuration.EIGHTH, isTriplet = true)
                    BarGridMode.TRIPLET_SIXTEENTH -> NoteDuration(BaseDuration.SIXTEENTH, isTriplet = true)
                    BarGridMode.STRAIGHT -> updatedBar.events[newCursor.eventIndex].duration
                }
            } else {
                state.activeDuration
            }

            state.copy(
                bars = updatedBars,
                cursor = newCursor,
                activeDuration = newActiveDuration
            )
        }
    }

    fun fillBarWithRests(barIndex: Int) {
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            val missing = bar.targetTicks - bar.totalTicks
            if (missing <= 0) return@updateAndSync state
            val fill = buildRestFill(missing, preferTriplet = bar.gridMode != BarGridMode.STRAIGHT)
            val updated = bar.copy(events = bar.events + fill)
            state.copy(
                bars = state.bars.toMutableList().apply { set(barIndex, updated) }
            )
        }
    }

    fun trimBarToMeter(barIndex: Int) {
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            if (!bar.isOverfull) return@updateAndSync state
            val trimmed = resizeEventsToTicks(bar.events, bar.targetTicks, bar.gridMode != BarGridMode.STRAIGHT)
            val updated = bar.copy(events = trimmed)
            val updatedCursor = if (state.cursor.barIndex == barIndex) {
                state.cursor.copy(eventIndex = state.cursor.eventIndex.coerceIn(0, trimmed.lastIndex))
            } else {
                state.cursor
            }
            state.copy(
                bars = state.bars.toMutableList().apply { set(barIndex, updated) },
                cursor = updatedCursor
            )
        }
    }

    fun addBar() {
        updateAndSync { state ->
            if (state.bars.size >= 16) return@updateAndSync state
            val lastBar = state.bars.lastOrNull()
            val lastTs = lastBar?.timeSignature ?: TimeSignature.FOUR_FOUR
            val lastGrid = lastBar?.gridMode ?: BarGridMode.STRAIGHT
            val newId = (state.bars.maxOfOrNull { it.id } ?: 0) + 1
            val newBar = createEmptyBar(id = newId, timeSignature = lastTs, gridMode = lastGrid)
            state.copy(bars = state.bars + newBar)
        }
    }

    fun copyBar(barIndex: Int) {
        updateAndSync { state ->
            if (state.bars.size >= 16) return@updateAndSync state
            val source = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            val newId = (state.bars.maxOfOrNull { it.id } ?: 0) + 1
            val cloned = source.copy(id = newId)
            val newList = state.bars.toMutableList().apply {
                add((barIndex + 1).coerceAtMost(size), cloned)
            }
            state.copy(bars = newList)
        }
    }

    fun clearBar(barIndex: Int) {
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            val emptyBar = createEmptyBar(bar.id, bar.timeSignature, bar.gridMode)
            val updatedBars = state.bars.toMutableList().apply { set(barIndex, emptyBar) }
            val updatedCursor = if (state.cursor.barIndex == barIndex) {
                state.cursor.copy(eventIndex = 0)
            } else {
                state.cursor
            }
            state.copy(bars = updatedBars, cursor = updatedCursor)
        }
    }

    fun removeBar(barIndex: Int) {
        updateAndSync { state ->
            if (state.bars.size <= 1) return@updateAndSync state
            val updated = state.bars.filterIndexed { index, _ -> index != barIndex }
            val nextBarIdx = state.cursor.barIndex.coerceIn(0, updated.lastIndex)
            val nextEventIdx = state.cursor.eventIndex.coerceIn(0, updated[nextBarIdx].events.lastIndex)
            state.copy(
                bars = updated,
                cursor = state.cursor.copy(barIndex = nextBarIdx, eventIndex = nextEventIdx)
            )
        }
    }

    fun setBarTimeSignature(barIndex: Int, timeSignature: TimeSignature) {
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            val updatedBar = if (bar.events.all { it.isRest }) {
                createEmptyBar(bar.id, timeSignature, bar.gridMode)
            } else {
                val rebuilt = resizeEventsToTicks(bar.events, timeSignature.totalTicks, bar.gridMode != BarGridMode.STRAIGHT)
                bar.copy(timeSignature = timeSignature, events = rebuilt)
            }
            val updatedBars = state.bars.toMutableList().apply {
                set(barIndex, updatedBar)
            }
            val safeEvent = if (state.cursor.barIndex == barIndex) {
                state.cursor.eventIndex.coerceIn(0, updatedBar.events.lastIndex)
            } else {
                state.cursor.eventIndex
            }
            state.copy(
                bars = updatedBars,
                cursor = state.cursor.copy(eventIndex = safeEvent)
            )
        }
    }

    private fun resizeEventsToTicks(
        events: List<TabEvent>,
        targetTicks: Int,
        preferTriplet: Boolean = false
    ): List<TabEvent> {
        val result = mutableListOf<TabEvent>()
        var acc = 0
        for (ev in events) {
            if (acc + ev.duration.ticks <= targetTicks) {
                result.add(ev)
                acc += ev.duration.ticks
            } else {
                break
            }
        }
        val rem = targetTicks - acc
        if (rem > 0) {
            result.addAll(buildRestFill(rem, preferTriplet))
        }
        return result
    }

    fun buildRestFill(ticks: Int, preferTriplet: Boolean = false): List<TabEvent> {
        val list = mutableListOf<TabEvent>()
        var rem = ticks
        while (rem > 0) {
            val d = when {
                preferTriplet && rem >= 8 && rem % 8 == 0 && rem % 24 != 0 -> NoteDuration(BaseDuration.EIGHTH, isTriplet = true)
                preferTriplet && rem >= 4 && rem % 4 == 0 && rem % 12 != 0 -> NoteDuration(BaseDuration.SIXTEENTH, isTriplet = true)
                rem >= 96 -> NoteDuration(BaseDuration.WHOLE)
                rem >= 72 && rem % 24 == 0 -> NoteDuration(BaseDuration.HALF, isDotted = true)
                rem >= 48 -> NoteDuration(BaseDuration.HALF)
                rem >= 36 && rem % 12 == 0 -> NoteDuration(BaseDuration.QUARTER, isDotted = true)
                rem >= 24 -> NoteDuration(BaseDuration.QUARTER)
                rem >= 18 && rem % 6 == 0 -> NoteDuration(BaseDuration.EIGHTH, isDotted = true)
                rem >= 16 && rem % 8 == 0 && rem % 12 != 0 -> NoteDuration(BaseDuration.EIGHTH, isTriplet = true)
                rem >= 12 -> NoteDuration(BaseDuration.EIGHTH)
                rem >= 8 && rem % 8 == 0 -> NoteDuration(BaseDuration.EIGHTH, isTriplet = true)
                rem >= 6 -> NoteDuration(BaseDuration.SIXTEENTH)
                rem >= 4 && rem % 4 == 0 -> NoteDuration(BaseDuration.SIXTEENTH, isTriplet = true)
                else -> NoteDuration(BaseDuration.THIRTY_SECOND)
            }
            list.add(TabEvent(d, emptyMap()))
            rem -= d.ticks
            if (d.ticks <= 0) break
        }
        return list
    }

    private inline fun updateAndSync(transform: (TabEditorUiState) -> TabEditorUiState) {
        _uiState.update { current ->
            val next = transform(current)
            syncAudioSnapshot(next)
            next
        }
    }

    private fun syncAudioSnapshot(state: TabEditorUiState) {
        audioEngine.updateSnapshot(
            AudioPlaybackSnapshot(
                bpm = state.bpm,
                clickEnabled = state.clickEnabled,
                guitarKnob = state.guitarKnob,
                driveKnob = state.driveKnob,
                toneKnob = state.toneKnob,
                clickKnob = state.clickKnob,
                tuning = state.tuning,
                bars = state.bars
            )
        )
    }

    override fun onCleared() {
        audioEngine.stop()
        super.onCleared()
    }
}
