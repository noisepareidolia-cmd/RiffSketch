package com.example.model

enum class AppLanguage(val shortCode: String) {
    UK("UA"),
    EN("EN")
}

enum class BarGridMode(val badgeText: String) {
    STRAIGHT("4/4"),
    TRIPLET_EIGHTH("3"),
    TRIPLET_SIXTEENTH("6")
}

enum class GuitarTuning(
    val displayName: String,
    val stringLabels: List<String>,
    val openMidiNotes: List<Int>
) {
    STANDARD_E(
        displayName = "E Std",
        stringLabels = listOf("e", "B", "G", "D", "A", "E"),
        openMidiNotes = listOf(64, 59, 55, 50, 45, 40)
    ),
    DROP_D(
        displayName = "Drop D",
        stringLabels = listOf("e", "B", "G", "D", "A", "D"),
        openMidiNotes = listOf(64, 59, 55, 50, 45, 38)
    ),
    D_STANDARD(
        displayName = "D Std",
        stringLabels = listOf("d", "A", "F", "C", "G", "D"),
        openMidiNotes = listOf(62, 57, 53, 48, 43, 38)
    ),
    DROP_C(
        displayName = "Drop C",
        stringLabels = listOf("d", "A", "F", "C", "G", "C"),
        openMidiNotes = listOf(62, 57, 53, 48, 43, 36)
    ),
    DROP_A(
        displayName = "Drop A",
        stringLabels = listOf("B", "F#", "D", "A", "E", "A"),
        openMidiNotes = listOf(59, 54, 50, 45, 40, 33)
    ),
    OPEN_G(
        displayName = "Open G",
        stringLabels = listOf("d", "B", "G", "D", "G", "D"),
        openMidiNotes = listOf(62, 59, 55, 50, 43, 38)
    ),
    STANDARD_8(
        displayName = "8 Std",
        stringLabels = listOf("e", "B", "G", "D", "A", "E", "B", "F#"),
        openMidiNotes = listOf(64, 59, 55, 50, 45, 40, 35, 30)
    ),
    DROP_E_8(
        displayName = "8 Drop E",
        stringLabels = listOf("e", "B", "G", "D", "A", "E", "B", "E"),
        openMidiNotes = listOf(64, 59, 55, 50, 45, 40, 35, 28)
    );

    val stringCount: Int
        get() = stringLabels.size

    val maxStringIndex: Int
        get() = (stringCount - 1).coerceAtLeast(0)
}

data class TimeSignature(
    val numerator: Int,
    val denominator: Int
) {
    val label: String
        get() = "$numerator/$denominator"

    /** 24 ticks = 1 quarter note (divisible by 2, 3, 4, 6, 8 for 1/1..1/32, dotted, and triplet). */
    val totalTicks: Int
        get() = (numerator * 96) / denominator

    val ticksPerBeat: Int
        get() = (96 / denominator).coerceAtLeast(1)

    companion object {
        val FOUR_FOUR = TimeSignature(4, 4)
        val THREE_FOUR = TimeSignature(3, 4)
        val TWO_FOUR = TimeSignature(2, 4)
        val FIVE_FOUR = TimeSignature(5, 4)
        val SIX_FOUR = TimeSignature(6, 4)
        val FIVE_EIGHT = TimeSignature(5, 8)
        val SIX_EIGHT = TimeSignature(6, 8)
        val SEVEN_EIGHT = TimeSignature(7, 8)
        val NINE_EIGHT = TimeSignature(9, 8)
        val TWELVE_EIGHT = TimeSignature(12, 8)

        val entries: List<TimeSignature> = listOf(
            FOUR_FOUR,
            THREE_FOUR,
            TWO_FOUR,
            FIVE_FOUR,
            SIX_FOUR,
            FIVE_EIGHT,
            SIX_EIGHT,
            SEVEN_EIGHT,
            NINE_EIGHT,
            TWELVE_EIGHT
        )

        fun fromTotalTicks(totalTicks: Int, preferredDenominator: Int = 4): TimeSignature {
            val safeTicks = totalTicks.coerceAtLeast(3)
            val candidateDenominators = when (preferredDenominator) {
                2 -> listOf(2, 4, 8, 16, 32, 12, 24, 48, 96)
                8 -> listOf(8, 4, 16, 32, 12, 24, 48, 96)
                16 -> listOf(16, 8, 4, 32, 24, 12, 48, 96)
                32 -> listOf(32, 16, 8, 4, 24, 12, 48, 96)
                else -> listOf(4, 8, 16, 32, 12, 24, 48, 96)
            }
            for (denom in candidateDenominators) {
                if (96 % denom == 0) {
                    val beatTicks = 96 / denom
                    if (safeTicks % beatTicks == 0) {
                        return TimeSignature(numerator = safeTicks / beatTicks, denominator = denom)
                    }
                }
            }
            return TimeSignature(numerator = safeTicks, denominator = 96)
        }
    }
}

enum class BaseDuration(
    val baseTicks: Int,
    val label: String,
    val beamCount: Int,
    val isHalfStem: Boolean = false,
    val hasStem: Boolean = true,
    val widthWeight: Float = 1.0f
) {
    WHOLE(96, "1/1", beamCount = 0, hasStem = false, widthWeight = 2.0f),
    HALF(48, "1/2", beamCount = 0, isHalfStem = true, hasStem = true, widthWeight = 1.65f),
    QUARTER(24, "1/4", beamCount = 0, widthWeight = 1.28f),
    EIGHTH(12, "1/8", beamCount = 1, widthWeight = 1.05f),
    SIXTEENTH(6, "1/16", beamCount = 2, widthWeight = 0.92f),
    THIRTY_SECOND(3, "1/32", beamCount = 3, widthWeight = 0.85f)
}

data class NoteDuration(
    val base: BaseDuration = BaseDuration.QUARTER,
    val isDotted: Boolean = false,
    val isTriplet: Boolean = false
) {
    val ticks: Int
        get() = when {
            isDotted && base != BaseDuration.THIRTY_SECOND -> (base.baseTicks * 3) / 2
            isTriplet && base.supportsTriplet -> (base.baseTicks * 2) / 3
            else -> base.baseTicks
        }

    val quarterMultiplier: Double
        get() = ticks / 24.0

    val widthWeight: Float
        get() = base.widthWeight * (if (isDotted) 1.12f else if (isTriplet) 0.94f else 1.0f)

    val label: String
        get() = buildString {
            append(base.label)
            if (isDotted) append(".")
            if (isTriplet) append("₃")
        }
}

val BaseDuration.supportsTriplet: Boolean
    get() = this == BaseDuration.HALF ||
        this == BaseDuration.QUARTER ||
        this == BaseDuration.EIGHTH ||
        this == BaseDuration.SIXTEENTH

fun formatTicksAsFraction(absTicks: Int): String {
    if (absTicks <= 0) return "0"
    when (absTicks) {
        96 -> return "1/1"
        48 -> return "1/2"
        32 -> return "1/2₃"
        24 -> return "1/4"
        16 -> return "1/4₃"
        12 -> return "1/8"
        8 -> return "1/8₃"
        6 -> return "1/16"
        4 -> return "1/16₃"
        3 -> return "1/32"
    }
    if (absTicks % 3 == 0) {
        var num = absTicks / 3
        var den = 32
        while (num % 2 == 0 && den > 1) {
            num /= 2
            den /= 2
        }
        return "$num/$den"
    }
    val beats = absTicks / 24.0
    return if (beats == beats.toInt().toDouble()) {
        "${beats.toInt()}/4"
    } else {
        String.format(java.util.Locale.US, "%.2f", beats).trimEnd('0').trimEnd('.') + "♩"
    }
}

enum class TechniqueType(val shortLabel: String, val fullName: String) {
    PALM_MUTE("PM", "Palm Mute"),
    HAMMER_PULL("H/P", "Hammer-On / Pull-Off"),
    SLIDE("/", "Slide"),
    BEND("↑b", "Bend"),
    VIBRATO("~", "Vibrato"),
    HARMONIC("<>", "Harmonic"),
    GHOST("()", "Ghost Note"),
    TIE("◡", "Tie"),
    ACCENT(">", "Accent"),
    LET_RING("LR", "Let Ring"),
    DEAD_NOTE("X", "Dead Note")
}

data class TabNote(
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
) {
    fun hasTechnique(type: TechniqueType): Boolean = when (type) {
        TechniqueType.PALM_MUTE -> palmMute
        TechniqueType.HAMMER_PULL -> hammerPull
        TechniqueType.SLIDE -> slide
        TechniqueType.BEND -> bend
        TechniqueType.VIBRATO -> vibrato
        TechniqueType.HARMONIC -> harmonic
        TechniqueType.GHOST -> ghostNote
        TechniqueType.TIE -> tie
        TechniqueType.ACCENT -> accent
        TechniqueType.LET_RING -> letRing
        TechniqueType.DEAD_NOTE -> deadNote
    }

    fun toggleTechnique(type: TechniqueType): TabNote = when (type) {
        TechniqueType.PALM_MUTE -> copy(palmMute = !palmMute, letRing = if (!palmMute) false else letRing)
        TechniqueType.HAMMER_PULL -> copy(hammerPull = !hammerPull)
        TechniqueType.SLIDE -> copy(slide = !slide)
        TechniqueType.BEND -> copy(bend = !bend)
        TechniqueType.VIBRATO -> copy(vibrato = !vibrato)
        TechniqueType.HARMONIC -> copy(harmonic = !harmonic, deadNote = if (!harmonic) false else deadNote)
        TechniqueType.GHOST -> copy(ghostNote = !ghostNote, accent = if (!ghostNote) false else accent)
        TechniqueType.TIE -> copy(tie = !tie)
        TechniqueType.ACCENT -> copy(accent = !accent, ghostNote = if (!accent) false else ghostNote)
        TechniqueType.LET_RING -> copy(letRing = !letRing, palmMute = if (!letRing) false else palmMute)
        TechniqueType.DEAD_NOTE -> copy(deadNote = !deadNote, harmonic = if (!deadNote) false else harmonic)
    }
}

data class TabEvent(
    val duration: NoteDuration = NoteDuration(BaseDuration.QUARTER),
    val notes: Map<Int, TabNote> = emptyMap(),
    val isExplicitRest: Boolean = false
) {
    val isRest: Boolean get() = notes.isEmpty()
    val shouldDrawRest: Boolean get() = notes.isEmpty() && isExplicitRest
    val isFilledForBar: Boolean get() = notes.isNotEmpty() || isExplicitRest
}

data class TabBar(
    val id: Int,
    val timeSignature: TimeSignature = TimeSignature.FOUR_FOUR,
    val gridMode: BarGridMode = BarGridMode.STRAIGHT,
    val events: List<TabEvent>
) {
    val totalTicks: Int
        get() = events.sumOf { if (it.isFilledForBar) it.duration.ticks else 0 }

    val targetTicks: Int
        get() = timeSignature.totalTicks

    val tickDelta: Int
        get() = totalTicks - targetTicks

    val isClosed: Boolean
        get() = totalTicks == targetTicks

    val isUnderfull: Boolean
        get() = totalTicks < targetTicks

    val isOverfull: Boolean
        get() = totalTicks > targetTicks
}

data class TabCursor(
    val barIndex: Int = 0,
    val eventIndex: Int = 0,
    val stringIndex: Int = 5
)

data class KnobState(
    val value: Int,
    val isMuted: Boolean = false
)

data class SavedRiffSummary(
    val id: Long,
    val title: String,
    val bpm: Int,
    val tuning: GuitarTuning,
    val barsCount: Int,
    val updatedAtMs: Long
)

data class LoadedRiffData(
    val id: Long?,
    val title: String?,
    val bpm: Int,
    val clickEnabled: Boolean,
    val tuning: GuitarTuning,
    val guitarKnob: KnobState,
    val driveKnob: KnobState,
    val toneKnob: KnobState,
    val clickKnob: KnobState,
    val bars: List<TabBar>
)

data class TabSelectionRange(
    val barIndex: Int,
    val startEventIndex: Int,
    val endEventIndex: Int
) {
    val minIndex: Int get() = minOf(startEventIndex, endEventIndex)
    val maxIndex: Int get() = maxOf(startEventIndex, endEventIndex)
    val count: Int get() = maxIndex - minIndex + 1
}

data class TabEditorUiState(
    val language: AppLanguage = AppLanguage.UK,
    val bpm: Int = 120,
    val isPlaying: Boolean = false,
    val clickEnabled: Boolean = true,
    val showTonePanel: Boolean = false,
    val guitarKnob: KnobState = KnobState(90),
    val driveKnob: KnobState = KnobState(45),
    val toneKnob: KnobState = KnobState(72),
    val clickKnob: KnobState = KnobState(75),
    val tuning: GuitarTuning = GuitarTuning.STANDARD_E,
    val bars: List<TabBar> = emptyList(),
    val cursor: TabCursor = TabCursor(),
    val activeDuration: NoteDuration = NoteDuration(BaseDuration.QUARTER),
    val playingBarIndex: Int = -1,
    val playingEventIndex: Int = -1,
    val activeRiffId: Long? = null,
    val activeRiffTitle: String? = null,
    val savedRiffs: List<SavedRiffSummary> = emptyList(),
    val isSelecting: Boolean = false,
    val selectionRange: TabSelectionRange? = null,
    val clipboardEvents: List<TabEvent> = emptyList()
)
