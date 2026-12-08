package com.example.ui.strings

import com.example.model.AppLanguage
import com.example.model.BarGridMode
import com.example.model.NoteDuration
import com.example.model.TechniqueType

data class AppStrings(
    val headerSubtitle: (Int, String) -> String,
    val headerBarLabel: (Int, Int) -> String,
    val headerStepLabel: (Int, Int) -> String,
    val bpmLabel: String,
    val play: String,
    val stop: String,
    val clickLabel: String,
    val tonePanelLabel: String,
    val knobGuitar: String,
    val knobDrive: String,
    val barTitle: (Int) -> String,
    val barClear: String,
    val addBar: (Int) -> String,
    val selectNotesButton: String,
    val selectingBadge: (Int) -> String,
    val copyNotesButton: (Int) -> String,
    val pasteNotesButton: (Int) -> String,
    val copiedToast: (Int) -> String,
    val pastedToast: (Int) -> String,
    val fillRestsButton: String,
    val trimBarButton: String,
    val addSlotButton: String,
    val removeSlotButton: String,
    val restButton: String,
    val closedStatus: String,
    val underStatus: (String) -> String,
    val overStatus: (String) -> String,
    val beatsUnit: String,
    val ticksUnit: String,
    val tripletLabel: String,
    val dotLabel: String,
    val gridLabel: (BarGridMode) -> String,
    val techniqueHint: (TechniqueType) -> String,
    val prevNoteDesc: String,
    val nextNoteDesc: String,
    val stringUpDesc: String,
    val stringDownDesc: String,
    val deleteNoteDesc: String,
    val deleteBarDesc: String,
    val durationLabel: (NoteDuration) -> String,
    val saveButton: String,
    val riffsButton: (Int) -> String,
    val newRiffButton: String,
    val saveDialogTitle: String,
    val riffTitleLabel: String,
    val defaultRiffName: (Int) -> String,
    val saveAsNewButton: String,
    val updateCurrentButton: String,
    val cancelButton: String,
    val savedRiffsTitle: String,
    val savedRiffsSubtitle: String,
    val loadButton: String,
    val deleteRiffDesc: String,
    val emptySavedRiffs: String,
    val riffSavedToast: (String) -> String,
    val riffLoadedToast: (String) -> String,
    val newRiffToast: String,
    val activeBadge: String
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.UK -> UkStrings
    AppLanguage.EN -> EnStrings
}

private val UkStrings = AppStrings(
    headerSubtitle = { count, tuning ->
        val word = when {
            count % 10 == 1 && count % 100 != 11 -> "такт"
            count % 10 in 2..4 && count % 100 !in 12..14 -> "такти"
            else -> "тактів"
        }
        "$count $word • $tuning"
    },
    headerBarLabel = { cur, total -> "ТАКТ $cur/$total" },
    headerStepLabel = { cur, total -> "НОТА $cur/$total" },
    bpmLabel = "BPM",
    play = "Грати",
    stop = "Стоп",
    clickLabel = "Клік",
    tonePanelLabel = "Звук",
    knobGuitar = "Гітара",
    knobDrive = "Перегруз",
    barTitle = { n -> "Такт $n" },
    barClear = "Очистити",
    addBar = { n -> "+ Додати такт ($n)" },
    selectNotesButton = "Вибір",
    selectingBadge = { n -> "Вибрано: $n" },
    copyNotesButton = { n -> if (n > 1) "Копія ($n)" else "Копія" },
    pasteNotesButton = { n -> if (n > 0) "Вставити ($n)" else "Вставити" },
    copiedToast = { n -> "Скопійовано: $n" },
    pastedToast = { n -> "Вставлено: $n" },
    fillRestsButton = "+ Добити",
    trimBarButton = "Обрізати",
    addSlotButton = "+ Слот",
    removeSlotButton = "− Слот",
    restButton = "Пауза",
    closedStatus = "Закрито",
    underStatus = { missing -> "Не вистачає $missing" },
    overStatus = { extra -> "Перебір +$extra" },
    beatsUnit = "доль",
    ticksUnit = "тік",
    tripletLabel = "3 Тріоль",
    dotLabel = "• Крапка",
    gridLabel = { mode ->
        when (mode) {
            BarGridMode.STRAIGHT -> "Звич."
            BarGridMode.TRIPLET_EIGHTH -> "Тріоль 3"
            BarGridMode.TRIPLET_SIXTEENTH -> "Тріоль 6"
        }
    },
    techniqueHint = { tech ->
        when (tech) {
            TechniqueType.PALM_MUTE -> "Глушіння (PM)"
            TechniqueType.HAMMER_PULL -> "Легато (H/P)"
            TechniqueType.SLIDE -> "Слайд"
            TechniqueType.BEND -> "Бенд"
            TechniqueType.VIBRATO -> "Вібрато"
            TechniqueType.HARMONIC -> "Флажолет"
            TechniqueType.GHOST -> "Привид"
            TechniqueType.TIE -> "Ліга"
            TechniqueType.ACCENT -> "Акцент"
            TechniqueType.LET_RING -> "Дзвін (LR)"
            TechniqueType.DEAD_NOTE -> "Глуха (X)"
        }
    },
    prevNoteDesc = "Попередня нота",
    nextNoteDesc = "Наступна нота",
    stringUpDesc = "Струна вище",
    stringDownDesc = "Струна нижче",
    deleteNoteDesc = "Видалити ноту",
    deleteBarDesc = "Видалити такт",
    durationLabel = { d -> d.label },
    saveButton = "Зберегти",
    riffsButton = { n -> if (n > 0) "Рифи ($n)" else "Рифи" },
    newRiffButton = "Новий",
    saveDialogTitle = "Зберегти риф",
    riffTitleLabel = "Назва рифу",
    defaultRiffName = { n -> "Риф $n" },
    saveAsNewButton = "Як новий",
    updateCurrentButton = "Оновити",
    cancelButton = "Скасувати",
    savedRiffsTitle = "Збережені рифи",
    savedRiffsSubtitle = "У памʼяті телефону",
    loadButton = "Завантажити",
    deleteRiffDesc = "Видалити риф",
    emptySavedRiffs = "Поки що немає збережених рифів.\nНатисніть «Зберегти», щоб додати поточний риф.",
    riffSavedToast = { name -> "Збережено: $name" },
    riffLoadedToast = { name -> "Завантажено: $name" },
    newRiffToast = "Створено новий чистий риф",
    activeBadge = "Відкрито"
)

private val EnStrings = AppStrings(
    headerSubtitle = { count, tuning ->
        val word = if (count == 1) "bar" else "bars"
        "$count $word • $tuning"
    },
    headerBarLabel = { cur, total -> "BAR $cur/$total" },
    headerStepLabel = { cur, total -> "STEP $cur/$total" },
    bpmLabel = "BPM",
    play = "Play",
    stop = "Stop",
    clickLabel = "Click",
    tonePanelLabel = "Tone",
    knobGuitar = "Guitar",
    knobDrive = "Drive",
    barTitle = { n -> "Bar $n" },
    barClear = "Clear",
    addBar = { n -> "+ Add bar ($n)" },
    selectNotesButton = "Select",
    selectingBadge = { n -> "Selected: $n" },
    copyNotesButton = { n -> if (n > 1) "Copy ($n)" else "Copy" },
    pasteNotesButton = { n -> if (n > 0) "Paste ($n)" else "Paste" },
    copiedToast = { n -> "Copied: $n" },
    pastedToast = { n -> "Pasted: $n" },
    fillRestsButton = "+ Fill",
    trimBarButton = "Trim",
    addSlotButton = "+ Slot",
    removeSlotButton = "− Slot",
    restButton = "Rest",
    closedStatus = "Closed",
    underStatus = { missing -> "Need $missing" },
    overStatus = { extra -> "Over +$extra" },
    beatsUnit = "beats",
    ticksUnit = "tk",
    tripletLabel = "3 Triplet",
    dotLabel = "• Dot",
    gridLabel = { mode ->
        when (mode) {
            BarGridMode.STRAIGHT -> "Straight"
            BarGridMode.TRIPLET_EIGHTH -> "Triplet 3"
            BarGridMode.TRIPLET_SIXTEENTH -> "Triplet 6"
        }
    },
    techniqueHint = { tech -> tech.fullName },
    prevNoteDesc = "Previous note",
    nextNoteDesc = "Next note",
    stringUpDesc = "String up",
    stringDownDesc = "String down",
    deleteNoteDesc = "Delete note",
    deleteBarDesc = "Delete bar",
    durationLabel = { d -> d.label },
    saveButton = "Save",
    riffsButton = { n -> if (n > 0) "Riffs ($n)" else "Riffs" },
    newRiffButton = "New",
    saveDialogTitle = "Save Riff",
    riffTitleLabel = "Riff name",
    defaultRiffName = { n -> "Riff $n" },
    saveAsNewButton = "Save new",
    updateCurrentButton = "Update",
    cancelButton = "Cancel",
    savedRiffsTitle = "Saved Riffs",
    savedRiffsSubtitle = "Stored in phone memory",
    loadButton = "Load",
    deleteRiffDesc = "Delete riff",
    emptySavedRiffs = "No saved riffs yet.\nTap «Save» to keep your current riff.",
    riffSavedToast = { name -> "Saved: $name" },
    riffLoadedToast = { name -> "Loaded: $name" },
    newRiffToast = "New empty riff",
    activeBadge = "Active"
)
