package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackController
import com.example.audio.AudioPlaybackSnapshot
import com.example.audio.GuitarAudioEngine
import com.example.data.RiffStorageRepository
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
import com.example.model.TabSelectionRange
import com.example.model.TechniqueType
import com.example.model.TimeSignature
import com.example.model.supportsTriplet
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RiffViewModel(
    private val repository: RiffStorageRepository? = null,
    private val audioEngine: AudioPlaybackController = GuitarAudioEngine()
) : ViewModel() {

    private var lastDigitCursor: TabCursor? = null
    private var lastDigitTimeMs: Long = 0L
    private var hasUserEdited: Boolean = false
    private var draftSaveJob: Job? = null

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<TabEditorUiState> = _uiState.asStateFlow()

    init {
        syncAudioSnapshot(_uiState.value)
        if (repository != null) {
            viewModelScope.launch {
                repository.savedRiffs.collect { riffs ->
                    _uiState.update { it.copy(savedRiffs = riffs) }
                }
            }
            viewModelScope.launch {
                val draft = repository.loadDraft()
                if (draft != null && !hasUserEdited) {
                    _uiState.update { current ->
                        val restored = current.copy(
                            bpm = draft.bpm,
                            clickEnabled = draft.clickEnabled,
                            tuning = draft.tuning,
                            guitarKnob = draft.guitarKnob,
                            driveKnob = draft.driveKnob,
                            toneKnob = draft.toneKnob,
                            clickKnob = draft.clickKnob,
                            bars = draft.bars,
                            cursor = TabCursor(0, 0, draft.tuning.maxStringIndex),
                            activeDuration = draft.bars.firstOrNull()?.events?.firstOrNull()?.duration
                                ?: NoteDuration(BaseDuration.QUARTER),
                            activeRiffId = draft.id,
                            activeRiffTitle = draft.title
                        )
                        syncAudioSnapshot(restored)
                        restored
                    }
                }
            }
        }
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
        val current = _uiState.value
        if (current.isPlaying) {
            stopPlayback()
        } else {
            val startBar = current.cursor.barIndex.coerceIn(0, (current.bars.size - 1).coerceAtLeast(0))
            val barEvents = current.bars.getOrNull(startBar)?.events.orEmpty()
            val startEvent = if (barEvents.isNotEmpty()) {
                current.cursor.eventIndex.coerceIn(0, barEvents.lastIndex)
            } else {
                0
            }
            startPlaybackFrom(barIndex = startBar, eventIndex = startEvent)
        }
    }

    private fun stopPlayback() {
        audioEngine.stop()
        _uiState.update { it.copy(isPlaying = false, playingBarIndex = -1, playingEventIndex = -1) }
    }

    private fun startPlaybackFrom(
        barIndex: Int,
        eventIndex: Int
    ) {
        val snapshot = _uiState.value
        if (snapshot.bars.isEmpty()) return
        val safeBar = barIndex.coerceIn(0, snapshot.bars.lastIndex)
        val barEvents = snapshot.bars[safeBar].events
        val safeEvent = if (barEvents.isNotEmpty()) eventIndex.coerceIn(0, barEvents.lastIndex) else 0

        syncAudioSnapshot(snapshot)
        _uiState.update { state ->
            state.copy(
                isPlaying = true,
                playingBarIndex = safeBar,
                playingEventIndex = safeEvent
            )
        }
        audioEngine.start(startBarIndex = safeBar, startEventIndex = safeEvent) { barIdx, evIdx ->
            _uiState.update { state ->
                if (!state.isPlaying && barIdx >= 0) state
                else if (barIdx < 0) state.copy(isPlaying = false, playingBarIndex = -1, playingEventIndex = -1)
                else state.copy(playingBarIndex = barIdx, playingEventIndex = evIdx)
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
        updateAndSync { state ->
            state.copy(
                tuning = tuning,
                cursor = state.cursor.copy(
                    stringIndex = state.cursor.stringIndex.coerceIn(0, tuning.maxStringIndex)
                )
            )
        }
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

    fun selectCell(barIndex: Int, eventIndex: Int, stringIndex: Int) {
        lastDigitCursor = null
        _uiState.update { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@update state
            val safeEventIdx = eventIndex.coerceIn(0, (bar.events.size - 1).coerceAtLeast(0))
            val event = bar.events.getOrNull(safeEventIdx) ?: return@update state
            val nextRange = if (state.isSelecting) {
                val curRange = state.selectionRange
                if (curRange != null && curRange.barIndex == barIndex) {
                    curRange.copy(endEventIndex = safeEventIdx)
                } else {
                    TabSelectionRange(barIndex, safeEventIdx, safeEventIdx)
                }
            } else {
                null
            }
            state.copy(
                cursor = TabCursor(barIndex, safeEventIdx, stringIndex.coerceIn(0, state.tuning.maxStringIndex)),
                selectionRange = nextRange
            )
        }
    }

    fun startSelectionAtCell(barIndex: Int, eventIndex: Int, stringIndex: Int) {
        lastDigitCursor = null
        _uiState.update { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@update state
            val safeEventIdx = eventIndex.coerceIn(0, (bar.events.size - 1).coerceAtLeast(0))
            if (bar.events.getOrNull(safeEventIdx) == null) return@update state
            state.copy(
                cursor = TabCursor(barIndex, safeEventIdx, stringIndex.coerceIn(0, state.tuning.maxStringIndex)),
                isSelecting = true,
                selectionRange = TabSelectionRange(barIndex, safeEventIdx, safeEventIdx)
            )
        }
    }

    fun toggleSelectionMode() {
        lastDigitCursor = null
        _uiState.update { state ->
            if (state.isSelecting) {
                state.copy(isSelecting = false, selectionRange = null)
            } else {
                val barIdx = state.cursor.barIndex.coerceIn(0, (state.bars.size - 1).coerceAtLeast(0))
                val bar = state.bars.getOrNull(barIdx)
                val evIdx = if (bar != null) state.cursor.eventIndex.coerceIn(0, (bar.events.size - 1).coerceAtLeast(0)) else 0
                state.copy(
                    isSelecting = true,
                    selectionRange = TabSelectionRange(barIdx, evIdx, evIdx)
                )
            }
        }
    }

    fun copySelectedNotes(onCopied: ((Int) -> Unit)? = null) {
        lastDigitCursor = null
        var copiedCount = 0
        _uiState.update { state ->
            val range = state.selectionRange
            val targetBarIdx = (range?.barIndex ?: state.cursor.barIndex).coerceIn(0, (state.bars.size - 1).coerceAtLeast(0))
            val bar = state.bars.getOrNull(targetBarIdx) ?: return@update state
            if (bar.events.isEmpty()) return@update state

            val minIdx = (range?.minIndex ?: state.cursor.eventIndex).coerceIn(0, bar.events.lastIndex)
            val maxIdx = (range?.maxIndex ?: state.cursor.eventIndex).coerceIn(minIdx, bar.events.lastIndex)

            val copied = bar.events.subList(minIdx, maxIdx + 1).map { ev ->
                ev.copy(notes = ev.notes.toMap())
            }
            copiedCount = copied.size
            state.copy(
                clipboardEvents = copied,
                isSelecting = false,
                selectionRange = null
            )
        }
        if (copiedCount > 0) {
            onCopied?.invoke(copiedCount)
        }
    }

    fun pasteCopiedNotes(onPasted: ((Int) -> Unit)? = null) {
        lastDigitCursor = null
        var pastedCount = 0
        updateAndSync { state ->
            val clip = state.clipboardEvents
            if (clip.isEmpty()) return@updateAndSync state

            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            if (bar.events.isEmpty()) return@updateAndSync state

            val clipCopies = clip.map { it.copy(notes = it.notes.toMap()) }
            val safeCurIdx = cur.eventIndex.coerceIn(0, bar.events.lastIndex)

            // If cursor is on empty rest slot(s), fill consecutive empty rests first before inserting extras
            var emptyRestRun = 0
            var scanIdx = safeCurIdx
            while (scanIdx < bar.events.size && bar.events[scanIdx].isRest && emptyRestRun < clipCopies.size) {
                emptyRestRun++
                scanIdx++
            }

            val updatedEvents = bar.events.toMutableList()
            val finalCursorIdx: Int
            if (emptyRestRun > 0) {
                for (i in 0 until emptyRestRun) {
                    updatedEvents[safeCurIdx + i] = clipCopies[i]
                }
                if (clipCopies.size > emptyRestRun) {
                    val extras = clipCopies.subList(emptyRestRun, clipCopies.size)
                    updatedEvents.addAll(safeCurIdx + emptyRestRun, extras)
                }
                finalCursorIdx = (safeCurIdx + clipCopies.size - 1).coerceIn(0, updatedEvents.lastIndex)
            } else {
                val insertIdx = (safeCurIdx + 1).coerceIn(0, updatedEvents.size)
                updatedEvents.addAll(insertIdx, clipCopies)
                finalCursorIdx = (insertIdx + clipCopies.size - 1).coerceIn(0, updatedEvents.lastIndex)
            }

            val normalizedEvents = normalizeBarSlots(updatedEvents, bar.targetTicks)
            val clampedCursorIdx = finalCursorIdx.coerceIn(0, normalizedEvents.lastIndex)

            pastedCount = clipCopies.size
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = normalizedEvents))
                },
                cursor = cur.copy(eventIndex = clampedCursorIdx),
                isSelecting = false,
                selectionRange = null
            )
        }
        if (pastedCount > 0) {
            onPasted?.invoke(pastedCount)
        }
    }

    fun moveCursorHorizontal(delta: Int) {
        lastDigitCursor = null
        if (delta == 0) return

        val snapshot = _uiState.value
        val bars = snapshot.bars
        if (bars.isEmpty()) return

        if (snapshot.isSelecting && snapshot.selectionRange != null) {
            _uiState.update { state ->
                val curBars = state.bars
                if (curBars.isEmpty()) return@update state
                val range = state.selectionRange ?: return@update state
                val selBarIdx = range.barIndex.coerceIn(0, curBars.lastIndex)
                val bar = curBars[selBarIdx]
                val nextE = (state.cursor.eventIndex + delta).coerceIn(0, bar.events.lastIndex)
                state.copy(
                    cursor = state.cursor.copy(barIndex = selBarIdx, eventIndex = nextE),
                    selectionRange = range.copy(endEventIndex = nextE)
                )
            }
            return
        }

        if (delta > 0) {
            val curBarIdx = snapshot.cursor.barIndex.coerceIn(0, bars.lastIndex)
            val curBar = bars[curBarIdx]
            val nextIdx = snapshot.cursor.eventIndex + delta
            if (nextIdx < curBar.events.size) {
                _uiState.update { state ->
                    val b = state.cursor.barIndex.coerceIn(0, state.bars.lastIndex)
                    val safeE = (state.cursor.eventIndex + delta).coerceIn(0, state.bars[b].events.lastIndex)
                    state.copy(cursor = state.cursor.copy(barIndex = b, eventIndex = safeE))
                }
            } else if (!curBar.isClosed) {
                if (curBar.isUnderfull) {
                    updateAndSync { state ->
                        val b = state.cursor.barIndex.coerceIn(0, state.bars.lastIndex)
                        val bar = state.bars[b]
                        if (!bar.isUnderfull) return@updateAndSync state
                        val newSlot = TabEvent(duration = state.activeDuration)
                        val updatedEvents = bar.events + newSlot
                        state.copy(
                            bars = state.bars.toMutableList().apply {
                                set(b, bar.copy(events = updatedEvents))
                            },
                            cursor = state.cursor.copy(barIndex = b, eventIndex = updatedEvents.lastIndex)
                        )
                    }
                } else {
                    _uiState.update { state ->
                        val b = state.cursor.barIndex.coerceIn(0, state.bars.lastIndex)
                        state.copy(
                            cursor = state.cursor.copy(
                                barIndex = b,
                                eventIndex = state.bars[b].events.lastIndex.coerceAtLeast(0)
                            )
                        )
                    }
                }
            } else {
                _uiState.update { state ->
                    val curBars = state.bars
                    var b = state.cursor.barIndex.coerceIn(0, curBars.lastIndex)
                    var e = state.cursor.eventIndex + delta
                    while (e >= curBars[b].events.size && b < curBars.lastIndex) {
                        if (!curBars[b].isClosed) break
                        e -= curBars[b].events.size
                        b++
                    }
                    e = e.coerceAtMost(curBars[b].events.lastIndex)
                    state.copy(cursor = state.cursor.copy(barIndex = b, eventIndex = e))
                }
            }
        } else {
            _uiState.update { state ->
                val curBars = state.bars
                var b = state.cursor.barIndex.coerceIn(0, curBars.lastIndex)
                var e = state.cursor.eventIndex + delta
                while (e < 0 && b > 0) {
                    b--
                    e += curBars[b].events.size
                }
                e = e.coerceAtLeast(0)
                state.copy(cursor = state.cursor.copy(barIndex = b, eventIndex = e))
            }
        }
    }

    fun moveCursorVertical(delta: Int) {
        lastDigitCursor = null
        _uiState.update { state ->
            val newStr = (state.cursor.stringIndex + delta).coerceIn(0, state.tuning.maxStringIndex)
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
                set(
                    cur.eventIndex,
                    event.copy(
                        duration = state.activeDuration,
                        notes = updatedNotes,
                        isExplicitRest = false
                    )
                )
            }
            val normalizedEvents = normalizeBarSlots(updatedEvents, bar.targetTicks)

            previewToPlay = Triple(cur.stringIndex, updatedNote, state.activeDuration)

            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = normalizedEvents))
                },
                cursor = cur.copy(eventIndex = cur.eventIndex.coerceIn(0, normalizedEvents.lastIndex))
            )
        }

        previewToPlay?.let { (strIdx, note, dur) ->
            audioEngine.previewNote(strIdx, note, dur)
        }
    }

    fun clearNoteInBar(barIndex: Int) {
        if (_uiState.value.cursor.barIndex == barIndex) {
            clearCurrentString()
        } else {
            val targetBar = _uiState.value.bars.getOrNull(barIndex) ?: return
            if (targetBar.events.isNotEmpty()) {
                selectCell(barIndex, 0, _uiState.value.cursor.stringIndex)
            }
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
                set(
                    cur.eventIndex,
                    event.copy(
                        notes = updatedNotes,
                        isExplicitRest = if (updatedNotes.isEmpty()) false else event.isExplicitRest
                    )
                )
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
            val nextExplicitRest = !(event.isRest && event.isExplicitRest)
            val updatedEvents = bar.events.toMutableList().apply {
                set(
                    cur.eventIndex,
                    event.copy(
                        duration = state.activeDuration,
                        notes = emptyMap(),
                        isExplicitRest = nextExplicitRest
                    )
                )
            }
            val normalizedEvents = normalizeBarSlots(updatedEvents, bar.targetTicks)
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = normalizedEvents))
                },
                cursor = cur.copy(eventIndex = cur.eventIndex.coerceIn(0, normalizedEvents.lastIndex))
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
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = updatedEvents))
                },
                cursor = cur.copy(eventIndex = insertIdx),
                isSelecting = false,
                selectionRange = null
            )
        }
    }

    fun removeCurrentEventSlot() {
        lastDigitCursor = null
        updateAndSync { state ->
            val cur = state.cursor
            val bar = state.bars.getOrNull(cur.barIndex) ?: return@updateAndSync state
            if (bar.events.size <= 1) {
                val cleared = listOf(TabEvent(duration = state.activeDuration))
                return@updateAndSync state.copy(
                    bars = state.bars.toMutableList().apply {
                        set(cur.barIndex, bar.copy(events = cleared))
                    },
                    isSelecting = false,
                    selectionRange = null
                )
            }
            val updatedEvents = bar.events.toMutableList().apply { removeAt(cur.eventIndex) }
            val nextIdx = cur.eventIndex.coerceIn(0, updatedEvents.lastIndex)
            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = updatedEvents))
                },
                cursor = cur.copy(eventIndex = nextIdx),
                isSelecting = false,
                selectionRange = null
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
                set(
                    cur.eventIndex,
                    event.copy(
                        duration = state.activeDuration,
                        notes = updatedNotes,
                        isExplicitRest = false
                    )
                )
            }
            val normalizedEvents = normalizeBarSlots(updatedEvents, bar.targetTicks)
            preview = Triple(cur.stringIndex, updatedNote, state.activeDuration)

            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = normalizedEvents))
                },
                cursor = cur.copy(eventIndex = cur.eventIndex.coerceIn(0, normalizedEvents.lastIndex))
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
            val normalizedEvents = normalizeBarSlots(updatedEvents, bar.targetTicks)

            state.copy(
                bars = state.bars.toMutableList().apply {
                    set(cur.barIndex, bar.copy(events = normalizedEvents))
                },
                cursor = cur.copy(eventIndex = cur.eventIndex.coerceIn(0, normalizedEvents.lastIndex)),
                activeDuration = desiredDuration
            )
        }
    }

    fun setBarGridMode(barIndex: Int, mode: BarGridMode) {
        lastDigitCursor = null
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            val hasNoFilledEvents = bar.events.none { it.isFilledForBar }
            val updatedBar = if (hasNoFilledEvents) {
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
                    BarGridMode.STRAIGHT -> state.activeDuration.copy(isTriplet = false)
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
            if (!bar.isUnderfull) return@updateAndSync state

            val lastFilledIdx = bar.events.indexOfLast { it.isFilledForBar }
            val prefixEvents = if (lastFilledIdx >= 0) {
                bar.events.subList(0, lastFilledIdx + 1).map { ev ->
                    if (!ev.isFilledForBar) ev.copy(isExplicitRest = true) else ev
                }
            } else {
                emptyList()
            }

            val prefixTicks = prefixEvents.sumOf { it.duration.ticks }
            val missing = bar.targetTicks - prefixTicks
            val finalEvents = if (missing > 0) {
                prefixEvents + buildRestFill(
                    ticks = missing,
                    preferTriplet = bar.gridMode != BarGridMode.STRAIGHT,
                    explicitRest = true
                )
            } else {
                prefixEvents
            }

            val safeEvents = finalEvents.ifEmpty { bar.events }
            val updated = bar.copy(events = safeEvents)
            val updatedCursor = if (state.cursor.barIndex == barIndex) {
                state.cursor.copy(eventIndex = state.cursor.eventIndex.coerceIn(0, safeEvents.lastIndex))
            } else {
                state.cursor
            }
            state.copy(
                bars = state.bars.toMutableList().apply { set(barIndex, updated) },
                cursor = updatedCursor
            )
        }
    }

    fun trimBarToMeter(barIndex: Int) {
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            if (!bar.isOverfull) return@updateAndSync state
            val trimmed = resizeEventsToTicks(
                events = bar.events,
                targetTicks = bar.targetTicks,
                preferTriplet = bar.gridMode != BarGridMode.STRAIGHT,
                fillRemainderAsExplicitRest = true
            )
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
            state.copy(
                bars = updatedBars,
                cursor = updatedCursor,
                isSelecting = false,
                selectionRange = null
            )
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
                cursor = state.cursor.copy(barIndex = nextBarIdx, eventIndex = nextEventIdx),
                isSelecting = false,
                selectionRange = null
            )
        }
    }

    fun setBarTimeSignature(barIndex: Int, timeSignature: TimeSignature) {
        updateAndSync { state ->
            val bar = state.bars.getOrNull(barIndex) ?: return@updateAndSync state
            val updatedBar = if (bar.events.none { it.isFilledForBar }) {
                createEmptyBar(bar.id, timeSignature, bar.gridMode)
            } else {
                val rebuilt = resizeEventsToTicks(
                    events = bar.events,
                    targetTicks = timeSignature.totalTicks,
                    preferTriplet = bar.gridMode != BarGridMode.STRAIGHT,
                    fillRemainderAsExplicitRest = false
                )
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

    private fun normalizeBarSlots(events: List<TabEvent>, targetTicks: Int): List<TabEvent> {
        val lastFilledIdx = events.indexOfLast { it.isFilledForBar }
        if (lastFilledIdx < 0) return events
        val filledTicks = events.sumOf { if (it.isFilledForBar) it.duration.ticks else 0 }
        return if (filledTicks >= targetTicks && lastFilledIdx < events.lastIndex) {
            events.subList(0, lastFilledIdx + 1)
        } else {
            events
        }
    }

    private fun resizeEventsToTicks(
        events: List<TabEvent>,
        targetTicks: Int,
        preferTriplet: Boolean = false,
        fillRemainderAsExplicitRest: Boolean = false
    ): List<TabEvent> {
        val lastFilledIdx = events.indexOfLast { it.isFilledForBar }
        val sourceEvents = if (lastFilledIdx >= 0) events.subList(0, lastFilledIdx + 1) else emptyList()
        val result = mutableListOf<TabEvent>()
        var acc = 0
        for (ev in sourceEvents) {
            if (!ev.isFilledForBar) continue
            if (acc + ev.duration.ticks <= targetTicks) {
                result.add(ev)
                acc += ev.duration.ticks
            } else {
                break
            }
        }
        val rem = targetTicks - acc
        if (rem > 0) {
            result.addAll(buildRestFill(rem, preferTriplet, explicitRest = fillRemainderAsExplicitRest))
        }
        return result.ifEmpty { listOf(TabEvent(duration = NoteDuration(BaseDuration.QUARTER))) }
    }

    fun buildRestFill(
        ticks: Int,
        preferTriplet: Boolean = false,
        explicitRest: Boolean = false
    ): List<TabEvent> {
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
                rem >= 9 && rem % 3 == 0 && rem % 6 != 0 -> NoteDuration(BaseDuration.SIXTEENTH, isDotted = true)
                rem >= 8 && rem % 8 == 0 -> NoteDuration(BaseDuration.EIGHTH, isTriplet = true)
                rem >= 6 -> NoteDuration(BaseDuration.SIXTEENTH)
                rem >= 4 && rem % 4 == 0 -> NoteDuration(BaseDuration.SIXTEENTH, isTriplet = true)
                else -> NoteDuration(BaseDuration.THIRTY_SECOND)
            }
            list.add(TabEvent(d, emptyMap(), isExplicitRest = explicitRest))
            rem -= d.ticks
            if (d.ticks <= 0) break
        }
        return list
    }

    fun saveCurrentRiff(
        title: String,
        saveAsNew: Boolean = false,
        onCompleted: ((String) -> Unit)? = null
    ) {
        val repo = repository ?: return
        val snapshot = _uiState.value
        val cleanTitle = title.trim().ifEmpty { "Riff ${snapshot.savedRiffs.size + 1}" }
        val targetId = if (saveAsNew) null else snapshot.activeRiffId
        viewModelScope.launch {
            val savedId = repo.saveRiff(targetId, cleanTitle, snapshot)
            _uiState.update { it.copy(activeRiffId = savedId, activeRiffTitle = cleanTitle) }
            repo.saveDraft(_uiState.value)
            onCompleted?.invoke(cleanTitle)
        }
    }

    fun loadSavedRiff(
        id: Long,
        onLoaded: ((String) -> Unit)? = null
    ) {
        val repo = repository ?: return
        if (_uiState.value.isPlaying) {
            audioEngine.stop()
        }
        lastDigitCursor = null
        hasUserEdited = true
        viewModelScope.launch {
            val loaded = repo.loadRiff(id) ?: return@launch
            _uiState.update { current ->
                val updated = current.copy(
                    isPlaying = false,
                    playingBarIndex = -1,
                    playingEventIndex = -1,
                    bpm = loaded.bpm,
                    clickEnabled = loaded.clickEnabled,
                    tuning = loaded.tuning,
                    guitarKnob = loaded.guitarKnob,
                    driveKnob = loaded.driveKnob,
                    toneKnob = loaded.toneKnob,
                    clickKnob = loaded.clickKnob,
                    bars = loaded.bars,
                    cursor = TabCursor(0, 0, loaded.tuning.maxStringIndex),
                    activeDuration = loaded.bars.firstOrNull()?.events?.firstOrNull()?.duration
                        ?: NoteDuration(BaseDuration.QUARTER),
                    activeRiffId = loaded.id,
                    activeRiffTitle = loaded.title,
                    isSelecting = false,
                    selectionRange = null
                )
                syncAudioSnapshot(updated)
                updated
            }
            repo.saveDraft(_uiState.value)
            onLoaded?.invoke(loaded.title ?: "")
        }
    }

    fun deleteSavedRiff(id: Long) {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteRiff(id)
            if (_uiState.value.activeRiffId == id) {
                _uiState.update { it.copy(activeRiffId = null, activeRiffTitle = null) }
                repo.saveDraft(_uiState.value)
            }
        }
    }

    fun createNewEmptyRiff() {
        if (_uiState.value.isPlaying) {
            audioEngine.stop()
        }
        lastDigitCursor = null
        hasUserEdited = true
        updateAndSync { current ->
            val freshBars = (1..4).map { id ->
                createEmptyBar(id = id, timeSignature = TimeSignature.FOUR_FOUR, gridMode = BarGridMode.STRAIGHT)
            }
            current.copy(
                isPlaying = false,
                playingBarIndex = -1,
                playingEventIndex = -1,
                bars = freshBars,
                cursor = TabCursor(0, 0, current.tuning.maxStringIndex),
                activeDuration = NoteDuration(BaseDuration.QUARTER),
                activeRiffId = null,
                activeRiffTitle = null,
                isSelecting = false,
                selectionRange = null
            )
        }
    }

    private inline fun updateAndSync(transform: (TabEditorUiState) -> TabEditorUiState) {
        hasUserEdited = true
        _uiState.update { current ->
            val next = transform(current)
            syncAudioSnapshot(next)
            next
        }
        scheduleDraftSave()
    }

    private fun scheduleDraftSave() {
        val repo = repository ?: return
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(300L)
            repo.saveDraft(_uiState.value)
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

class RiffViewModelFactory(
    private val repository: RiffStorageRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RiffViewModel::class.java)) {
            return RiffViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
