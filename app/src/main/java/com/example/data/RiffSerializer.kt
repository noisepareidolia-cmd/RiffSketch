package com.example.data

import com.example.model.BarGridMode
import com.example.model.BaseDuration
import com.example.model.GuitarTuning
import com.example.model.KnobState
import com.example.model.LoadedRiffData
import com.example.model.NoteDuration
import com.example.model.TabBar
import com.example.model.TabEditorUiState
import com.example.model.TabEvent
import com.example.model.TabNote
import com.example.model.TimeSignature
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class RiffSnapshotDto(
    val bpm: Int = 120,
    val clickEnabled: Boolean = true,
    val tuningName: String = GuitarTuning.STANDARD_E.name,
    val guitarKnob: KnobDto = KnobDto(90, false),
    val driveKnob: KnobDto = KnobDto(45, false),
    val toneKnob: KnobDto = KnobDto(72, false),
    val clickKnob: KnobDto = KnobDto(75, false),
    val bars: List<TabBarDto> = emptyList(),
    val activeRiffId: Long? = null,
    val activeRiffTitle: String? = null
)

@JsonClass(generateAdapter = true)
data class KnobDto(
    val value: Int = 75,
    val isMuted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TabBarDto(
    val numerator: Int = 4,
    val denominator: Int = 4,
    val gridModeName: String = BarGridMode.STRAIGHT.name,
    val events: List<TabEventDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TabEventDto(
    val baseDurationName: String = BaseDuration.QUARTER.name,
    val isDotted: Boolean = false,
    val isTriplet: Boolean = false,
    val isExplicitRest: Boolean = false,
    val notes: List<TabNoteDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TabNoteDto(
    val stringIndex: Int = 0,
    val fret: Int = 0,
    val palmMute: Boolean = false,
    val hammerPull: Boolean = false,
    val slide: Boolean = false,
    val bend: Boolean = false,
    val vibrato: Boolean = false,
    val harmonic: Boolean = false,
    val ghostNote: Boolean = false,
    val tie: Boolean = false,
    val accent: Boolean = false,
    val letRing: Boolean = false,
    val deadNote: Boolean = false
)

object RiffJsonSerializer {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val adapter by lazy {
        moshi.adapter(RiffSnapshotDto::class.java)
    }

    fun encode(state: TabEditorUiState, includeActiveMeta: Boolean = false): String {
        val dto = RiffSnapshotDto(
            bpm = state.bpm,
            clickEnabled = state.clickEnabled,
            tuningName = state.tuning.name,
            guitarKnob = KnobDto(state.guitarKnob.value, state.guitarKnob.isMuted),
            driveKnob = KnobDto(state.driveKnob.value, state.driveKnob.isMuted),
            toneKnob = KnobDto(state.toneKnob.value, state.toneKnob.isMuted),
            clickKnob = KnobDto(state.clickKnob.value, state.clickKnob.isMuted),
            bars = state.bars.map { bar ->
                TabBarDto(
                    numerator = bar.timeSignature.numerator,
                    denominator = bar.timeSignature.denominator,
                    gridModeName = bar.gridMode.name,
                    events = bar.events.map { ev ->
                        TabEventDto(
                            baseDurationName = ev.duration.base.name,
                            isDotted = ev.duration.isDotted,
                            isTriplet = ev.duration.isTriplet,
                            isExplicitRest = ev.isExplicitRest,
                            notes = ev.notes.entries
                                .sortedBy { it.key }
                                .map { (strIdx, n) ->
                                    TabNoteDto(
                                        stringIndex = strIdx,
                                        fret = n.fret,
                                        palmMute = n.palmMute,
                                        hammerPull = n.hammerPull,
                                        slide = n.slide,
                                        bend = n.bend,
                                        vibrato = n.vibrato,
                                        harmonic = n.harmonic,
                                        ghostNote = n.ghostNote,
                                        tie = n.tie,
                                        accent = n.accent,
                                        letRing = n.letRing,
                                        deadNote = n.deadNote
                                    )
                                }
                        )
                    }
                )
            },
            activeRiffId = if (includeActiveMeta) state.activeRiffId else null,
            activeRiffTitle = if (includeActiveMeta) state.activeRiffTitle else null
        )
        return adapter.toJson(dto)
    }

    fun decode(json: String, entityId: Long? = null, entityTitle: String? = null): LoadedRiffData? {
        val dto = runCatching { adapter.fromJson(json) }.getOrNull() ?: return null
        val tuning = GuitarTuning.entries.firstOrNull { it.name == dto.tuningName } ?: GuitarTuning.STANDARD_E
        val bars = dto.bars.mapIndexedNotNull { idx, barDto ->
            val events = barDto.events.map { evDto ->
                val base = BaseDuration.entries.firstOrNull { it.name == evDto.baseDurationName }
                    ?: BaseDuration.QUARTER
                val noteMap = evDto.notes
                    .filter { it.stringIndex in 0 until tuning.stringCount }
                    .associate { n ->
                        n.stringIndex to TabNote(
                            fret = n.fret.coerceIn(0, 24),
                            palmMute = n.palmMute,
                            hammerPull = n.hammerPull,
                            slide = n.slide,
                            bend = n.bend,
                            vibrato = n.vibrato,
                            harmonic = n.harmonic,
                            ghostNote = n.ghostNote,
                            tie = n.tie,
                            accent = n.accent,
                            letRing = n.letRing,
                            deadNote = n.deadNote
                        )
                    }
                TabEvent(
                    duration = NoteDuration(
                        base = base,
                        isDotted = evDto.isDotted,
                        isTriplet = evDto.isTriplet
                    ),
                    notes = noteMap,
                    isExplicitRest = evDto.isExplicitRest && noteMap.isEmpty()
                )
            }
            if (events.isEmpty()) return@mapIndexedNotNull null
            val num = barDto.numerator.coerceAtLeast(1)
            val den = barDto.denominator.coerceAtLeast(1)
            val grid = BarGridMode.entries.firstOrNull { it.name == barDto.gridModeName }
                ?: BarGridMode.STRAIGHT
            TabBar(
                id = idx + 1,
                timeSignature = TimeSignature(num, den),
                gridMode = grid,
                events = events
            )
        }
        if (bars.isEmpty()) return null

        return LoadedRiffData(
            id = entityId ?: dto.activeRiffId,
            title = entityTitle ?: dto.activeRiffTitle,
            bpm = dto.bpm.coerceIn(50, 300),
            clickEnabled = dto.clickEnabled,
            tuning = tuning,
            guitarKnob = KnobState(dto.guitarKnob.value.coerceIn(0, 100), dto.guitarKnob.isMuted),
            driveKnob = KnobState(dto.driveKnob.value.coerceIn(0, 100), dto.driveKnob.isMuted),
            toneKnob = KnobState(dto.toneKnob.value.coerceIn(0, 100), dto.toneKnob.isMuted),
            clickKnob = KnobState(dto.clickKnob.value.coerceIn(0, 100), dto.clickKnob.isMuted),
            bars = bars
        )
    }
}
