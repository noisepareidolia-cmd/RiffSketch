package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.RiffDatabase
import com.example.data.RoomRiffRepository
import com.example.model.AppLanguage
import com.example.model.GuitarTuning
import com.example.model.TabEditorUiState
import com.example.ui.components.GuitarProInputDock
import com.example.ui.components.NotebookPaperCanvas
import com.example.ui.components.SaveRiffDialog
import com.example.ui.components.SavedRiffsLibraryDialog
import com.example.ui.components.SketchyBpmSlider
import com.example.ui.components.SketchyButton
import com.example.ui.components.SketchyDropdownBox
import com.example.ui.components.SketchyLanguageToggle
import com.example.ui.components.SketchyRotaryKnobCard
import com.example.ui.components.TablatureBarCard
import com.example.ui.components.sketchyBorder
import com.example.ui.strings.AppStrings
import com.example.ui.strings.stringsFor
import com.example.ui.theme.AccentRust
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperSurface
import com.example.viewmodel.RiffViewModel
import com.example.viewmodel.RiffViewModelFactory
import kotlinx.coroutines.delay

@Composable
fun RiffStudioScreen(
    providedViewModel: RiffViewModel? = null
) {
    val context = LocalContext.current.applicationContext
    val viewModel: RiffViewModel = providedViewModel ?: viewModel(
        factory = remember(context) {
            RiffViewModelFactory(
                RoomRiffRepository(RiffDatabase.getInstance(context).savedRiffDao())
            )
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = stringsFor(state.language)

    var showSaveDialog by remember { mutableStateOf(false) }
    var showLibraryDialog by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(2200L)
            feedbackBanner = null
        }
    }

    val curBar = state.bars.getOrNull(state.cursor.barIndex)
    val curEvent = curBar?.events?.getOrNull(state.cursor.eventIndex)
    val curNote = curEvent?.notes?.get(state.cursor.stringIndex)

    NotebookPaperCanvas {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "app_header") {
                        TopAppHeaderBar(
                            state = state,
                            strings = strings,
                            onSelectLanguage = viewModel::setLanguage
                        )
                    }

                    item(key = "transport") {
                        TransportHeaderPanel(
                            state = state,
                            strings = strings,
                            onBpmChange = viewModel::setBpm,
                            onTogglePlay = viewModel::togglePlayback,
                            onToggleClick = viewModel::toggleClick,
                            onToggleTonePanel = viewModel::toggleTonePanel,
                            onSelectTuning = viewModel::setTuning,
                            onOpenSave = { showSaveDialog = true },
                            onOpenLibrary = { showLibraryDialog = true },
                            onNewRiff = {
                                viewModel.createNewEmptyRiff()
                                feedbackBanner = strings.newRiffToast
                            }
                        )
                    }

                    item(key = "knobs") {
                        AnimatedVisibility(visible = state.showTonePanel) {
                            KnobsGridPanel(
                                state = state,
                                strings = strings,
                                onGuitarChange = viewModel::setGuitarKnob,
                                onGuitarMute = viewModel::toggleGuitarMute,
                                onDriveChange = viewModel::setDriveKnob,
                                onDriveMute = viewModel::toggleDriveMute,
                                onToneChange = viewModel::setToneKnob,
                                onToneMute = viewModel::toggleToneMute,
                                onClickKnobChange = viewModel::setClickKnob,
                                onClickKnobMute = viewModel::toggleClickMute
                            )
                        }
                    }

                    itemsIndexed(
                        items = state.bars,
                        key = { _, bar -> bar.id }
                    ) { barIndex, bar ->
                        val isSelectedBar = state.cursor.barIndex == barIndex
                        val selectedEv = if (isSelectedBar) state.cursor.eventIndex else -1
                        val selectedStr = if (isSelectedBar) state.cursor.stringIndex else -1
                        val playheadEv = if (state.playingBarIndex == barIndex) state.playingEventIndex else -1

                        TablatureBarCard(
                            barIndex = barIndex,
                            bar = bar,
                            tuning = state.tuning,
                            strings = strings,
                            selectedEventIndex = selectedEv,
                            selectedStringIndex = selectedStr,
                            playingEventIndex = playheadEv,
                            canDeleteBar = state.bars.size > 1,
                            onTimeSignatureChange = { viewModel.setBarTimeSignature(barIndex, it) },
                            onGridModeChange = { viewModel.setBarGridMode(barIndex, it) },
                            onFillRests = { viewModel.fillBarWithRests(barIndex) },
                            onTrimToMeter = { viewModel.trimBarToMeter(barIndex) },
                            onCopyBar = { viewModel.copyBar(barIndex) },
                            onClearBar = { viewModel.clearBar(barIndex) },
                            onDeleteBar = { viewModel.removeBar(barIndex) },
                            onCellClick = { eventIdx, strIdx ->
                                viewModel.selectCell(barIndex, eventIdx, strIdx)
                            }
                        )
                    }

                    item(key = "add_bar_footer") {
                        SketchyButton(
                            onClick = viewModel::addBar,
                            hatched = true,
                            minHeight = 44.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_bar_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Add, null, tint = InkBlack, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.addBar(state.bars.size),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = InkBlack
                                )
                            }
                        }
                    }
                }

                GuitarProInputDock(
                    activeDuration = state.activeDuration,
                    currentNote = curNote,
                    strings = strings,
                    onMoveHorizontal = viewModel::moveCursorHorizontal,
                    onMoveVertical = viewModel::moveCursorVertical,
                    onInsertSlot = viewModel::insertEventSlotAfterCursor,
                    onRemoveSlot = viewModel::removeCurrentEventSlot,
                    onSelectBaseDuration = viewModel::selectDuration,
                    onToggleDotted = viewModel::toggleDotted,
                    onToggleTriplet = viewModel::toggleTriplet,
                    onToggleTechnique = viewModel::toggleTechnique,
                    onEnterFretDigit = { viewModel.enterFretDigit(it) },
                    onClearString = viewModel::clearCurrentString,
                    onMakeRest = viewModel::makeCurrentEventRest
                )
            }

            if (feedbackBanner != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .background(InkBlack)
                        .sketchyBorder(strokeColor = PaperSurface, doubleStroke = false)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = feedbackBanner!!,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = PaperSurface
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        SaveRiffDialog(
            initialTitle = state.activeRiffTitle ?: strings.defaultRiffName(state.savedRiffs.size + 1),
            isUpdatingExisting = state.activeRiffId != null,
            strings = strings,
            onDismiss = { showSaveDialog = false },
            onSave = { title, saveAsNew ->
                showSaveDialog = false
                viewModel.saveCurrentRiff(title = title, saveAsNew = saveAsNew) { savedTitle ->
                    feedbackBanner = strings.riffSavedToast(savedTitle)
                }
            }
        )
    }

    if (showLibraryDialog) {
        SavedRiffsLibraryDialog(
            riffs = state.savedRiffs,
            activeRiffId = state.activeRiffId,
            strings = strings,
            onDismiss = { showLibraryDialog = false },
            onLoadRiff = { riffId ->
                showLibraryDialog = false
                viewModel.loadSavedRiff(riffId) { loadedTitle ->
                    feedbackBanner = strings.riffLoadedToast(loadedTitle)
                }
            },
            onDeleteRiff = { riffId ->
                viewModel.deleteSavedRiff(riffId)
            }
        )
    }
}

@Composable
private fun TopAppHeaderBar(
    state: TabEditorUiState,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val activeBarIdx = if (state.isPlaying && state.playingBarIndex in state.bars.indices) {
        state.playingBarIndex
    } else {
        state.cursor.barIndex.coerceIn(0, (state.bars.size - 1).coerceAtLeast(0))
    }
    val activeBar = state.bars.getOrNull(activeBarIdx)
    val totalSteps = activeBar?.events?.size ?: 1
    val activeStepIdx = if (state.isPlaying && state.playingEventIndex in 0 until totalSteps) {
        state.playingEventIndex
    } else {
        state.cursor.eventIndex.coerceIn(0, (totalSteps - 1).coerceAtLeast(0))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // App ring + handwritten title + subtitle
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(11.dp)) {
                if (state.isPlaying) {
                    drawCircle(color = AccentRust)
                } else {
                    drawCircle(color = InkBlack, style = Stroke(width = 2.dp.toPx()))
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = CaveatFontFamily,
                        fontSize = 25.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic
                    ),
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val summaryText = strings.headerSubtitle(state.bars.size, state.tuning.displayName)
                val fullSubtitle = if (!state.activeRiffTitle.isNullOrBlank()) {
                    "${state.activeRiffTitle} • $summaryText"
                } else {
                    summaryText
                }
                Text(
                    text = fullSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Segmented [UA | EN] toggle matching reference screenshot
        SketchyLanguageToggle(
            language = state.language,
            onSelectLanguage = onSelectLanguage,
            modifier = Modifier.testTag("language_toggle_group")
        )

        // Compact stacked Bar / step readout box so app title never gets clipped
        Column(
            modifier = Modifier
                .height(34.dp)
                .background(PaperSurface)
                .sketchyBorder(doubleStroke = false)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = strings.headerBarLabel(activeBarIdx + 1, state.bars.size.coerceAtLeast(1)),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = InkBlack,
                maxLines = 1
            )
            Text(
                text = strings.headerStepLabel(activeStepIdx + 1, totalSteps.coerceAtLeast(1)),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = InkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TransportHeaderPanel(
    state: TabEditorUiState,
    strings: AppStrings,
    onBpmChange: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleClick: () -> Unit,
    onToggleTonePanel: () -> Unit,
    onSelectTuning: (GuitarTuning) -> Unit,
    onOpenSave: () -> Unit,
    onOpenLibrary: () -> Unit,
    onNewRiff: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PaperSurface)
            .sketchyBorder(doubleStroke = true)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: BPM readout + 50..300 Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = state.bpm.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = InkBlack
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = strings.bpmLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkBlack,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }

            SketchyBpmSlider(
                bpm = state.bpm,
                minBpm = 50,
                maxBpm = 300,
                onBpmChange = onBpmChange,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: [▶ Грати] [🔔 Клік] [🎛 Звук] [Строй ▾]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SketchyButton(
                onClick = onTogglePlay,
                inverted = true,
                minHeight = 40.dp,
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("play_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = if (state.isPlaying) AccentRust else PaperSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (state.isPlaying) strings.stop else strings.play,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = PaperSurface
                    )
                }
            }

            SketchyButton(
                onClick = onToggleClick,
                inverted = state.clickEnabled,
                minHeight = 40.dp,
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("click_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (state.clickEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                        contentDescription = null,
                        tint = if (state.clickEnabled) PaperSurface else InkBlack,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = strings.clickLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        color = if (state.clickEnabled) PaperSurface else InkBlack
                    )
                }
            }

            SketchyButton(
                onClick = onToggleTonePanel,
                inverted = state.showTonePanel,
                minHeight = 40.dp,
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("tone_panel_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = if (state.showTonePanel) PaperSurface else InkBlack,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = strings.tonePanelLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        color = if (state.showTonePanel) PaperSurface else InkBlack
                    )
                }
            }

            SketchyDropdownBox(
                selectedLabel = state.tuning.displayName,
                items = GuitarTuning.entries.map { it to it.displayName },
                onSelect = onSelectTuning,
                modifier = Modifier.width(92.dp)
            )
        }

        // Row 3: [💾 Зберегти] [📂 Рифи (N)] [+ Новий]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SketchyButton(
                onClick = onOpenSave,
                minHeight = 36.dp,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_riff_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.saveButton,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        color = InkBlack,
                        maxLines = 1
                    )
                }
            }

            SketchyButton(
                onClick = onOpenLibrary,
                hatched = state.savedRiffs.isNotEmpty(),
                minHeight = 36.dp,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("saved_riffs_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.riffsButton(state.savedRiffs.size),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        color = InkBlack,
                        maxLines = 1
                    )
                }
            }

            SketchyButton(
                onClick = onNewRiff,
                minHeight = 36.dp,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("new_riff_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.NoteAdd,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.newRiffButton,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                        color = InkBlack,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun KnobsGridPanel(
    state: TabEditorUiState,
    strings: AppStrings,
    onGuitarChange: (Int) -> Unit,
    onGuitarMute: () -> Unit,
    onDriveChange: (Int) -> Unit,
    onDriveMute: () -> Unit,
    onToneChange: (Int) -> Unit,
    onToneMute: () -> Unit,
    onClickKnobChange: (Int) -> Unit,
    onClickKnobMute: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SketchyRotaryKnobCard(
                title = strings.knobGuitar,
                valuePercent = state.guitarKnob.value,
                isMuted = state.guitarKnob.isMuted,
                onValueChange = onGuitarChange,
                onToggleMute = onGuitarMute,
                modifier = Modifier.weight(1f)
            )
            SketchyRotaryKnobCard(
                title = strings.knobDrive,
                valuePercent = state.driveKnob.value,
                isMuted = state.driveKnob.isMuted,
                onValueChange = onDriveChange,
                onToggleMute = onDriveMute,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SketchyRotaryKnobCard(
                title = strings.knobTone,
                valuePercent = state.toneKnob.value,
                isMuted = state.toneKnob.isMuted,
                onValueChange = onToneChange,
                onToggleMute = onToneMute,
                modifier = Modifier.weight(1f)
            )
            SketchyRotaryKnobCard(
                title = strings.knobClick,
                valuePercent = state.clickKnob.value,
                isMuted = state.clickKnob.isMuted,
                onValueChange = onClickKnobChange,
                onToggleMute = onClickKnobMute,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
