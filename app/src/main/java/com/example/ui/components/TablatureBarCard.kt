package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BarGridMode
import com.example.model.BaseDuration
import com.example.model.GuitarTuning
import com.example.model.NoteDuration
import com.example.model.TabBar
import com.example.model.TabEvent
import com.example.model.TimeSignature
import com.example.model.formatTicksAsFraction
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AccentRust
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.PaperLine
import com.example.ui.theme.PaperMuted
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.PlayheadHighlight

@Composable
fun TablatureBarCard(
    barIndex: Int,
    bar: TabBar,
    tuning: GuitarTuning,
    strings: AppStrings,
    selectedEventIndex: Int,
    selectedStringIndex: Int,
    selectedEventRange: IntRange? = null,
    playingEventIndex: Int,
    isPlayingBar: Boolean = playingEventIndex >= 0,
    canDeleteBar: Boolean,
    onTimeSignatureChange: (TimeSignature) -> Unit,
    onGridModeChange: (BarGridMode) -> Unit,
    onFillRests: () -> Unit,
    onTrimToMeter: () -> Unit,
    onClearNote: () -> Unit,
    onClearBar: () -> Unit,
    onDeleteBar: () -> Unit,
    onCellClick: (eventIndex: Int, stringIndex: Int) -> Unit,
    onCellLongClick: (eventIndex: Int, stringIndex: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val timeSigItems = TimeSignature.entries.map { it to it.label }
    val gridItems = BarGridMode.entries.map { it to strings.gridLabel(it) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bar_card_$barIndex")
            .background(PaperSurface)
            .sketchyBorder(
                strokeColor = if (isPlayingBar) AccentRust else InkBlack,
                doubleStroke = true
            )
            .padding(10.dp)
    ) {
        // Bar Header Row: Такт N, Time Signature, Triplet Grid Selector, Delete Note, Clear Bar, Delete Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = strings.barTitle(barIndex + 1),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isPlayingBar) AccentRust else InkBlack
            )

            SketchyDropdownBox(
                selectedLabel = bar.timeSignature.label,
                items = timeSigItems,
                onSelect = onTimeSignatureChange,
                height = 32.dp,
                modifier = Modifier.width(64.dp)
            )

            SketchyDropdownBox(
                selectedLabel = strings.gridLabel(bar.gridMode),
                items = gridItems,
                onSelect = onGridModeChange,
                inverted = bar.gridMode != BarGridMode.STRAIGHT,
                height = 32.dp,
                modifier = Modifier
                    .width(78.dp)
                    .testTag("bar_grid_dropdown_$barIndex")
            )

            Spacer(modifier = Modifier.weight(1f))

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .background(PaperSurface)
                    .sketchyBorder(doubleStroke = false)
                    .clickable(onClick = onClearNote)
                    .testTag("bar_clear_note_button_$barIndex"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = strings.deleteNoteDesc,
                    tint = InkBlack,
                    modifier = Modifier.size(15.dp)
                )
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .background(PaperSurface)
                    .sketchyBorder(doubleStroke = false)
                    .clickable(onClick = onClearBar)
                    .testTag("bar_clear_button_$barIndex"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CleaningServices,
                    contentDescription = strings.barClear,
                    tint = InkBlack,
                    modifier = Modifier.size(15.dp)
                )
            }

            if (canDeleteBar) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .background(PaperSurface)
                        .sketchyBorder(doubleStroke = false)
                        .clickable(onClick = onDeleteBar)
                        .testTag("bar_delete_button_$barIndex"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = strings.deleteBarDesc,
                        tint = InkBlack,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bar Meter Calculator Strip right above the tab staff
        BarCalculatorStrip(
            bar = bar,
            strings = strings,
            onFillRests = onFillRests,
            onTrimToMeter = onTrimToMeter,
            modifier = Modifier.testTag("bar_calculator_$barIndex")
        )

        Spacer(modifier = Modifier.height(6.dp))

        GuitarProTabStaff(
            bar = bar,
            tuning = tuning,
            selectedEventIndex = selectedEventIndex,
            selectedStringIndex = selectedStringIndex,
            selectedEventRange = selectedEventRange,
            playingEventIndex = playingEventIndex,
            onCellClick = onCellClick,
            onCellLongClick = onCellLongClick
        )
    }
}

@Composable
private fun BarCalculatorStrip(
    bar: TabBar,
    strings: AppStrings,
    onFillRests: () -> Unit,
    onTrimToMeter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val beatTicks = bar.timeSignature.ticksPerBeat.coerceAtLeast(1)
    val filledBeats = bar.totalTicks.toDouble() / beatTicks
    val filledBeatsText = if (filledBeats == filledBeats.toInt().toDouble()) {
        filledBeats.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", filledBeats).trimEnd('0').trimEnd('.')
    }
    val targetBeats = bar.timeSignature.numerator

    val statusText = when {
        bar.isClosed -> strings.closedStatus
        bar.isUnderfull -> strings.underStatus(formatTicksAsFraction(bar.targetTicks - bar.totalTicks))
        else -> strings.overStatus(formatTicksAsFraction(bar.totalTicks - bar.targetTicks))
    }

    val statusColor = if (bar.isClosed) InkBlack else AccentRust

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (bar.isClosed) PaperBackground else AccentRust.copy(alpha = 0.08f))
            .sketchyBorder(
                strokeColor = if (bar.isClosed) InkMuted else AccentRust,
                strokeWidth = 1.1.dp,
                overhang = 1.5.dp,
                doubleStroke = false
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (bar.isClosed) Icons.Filled.Check else Icons.Filled.WarningAmber,
            contentDescription = statusText,
            tint = statusColor,
            modifier = Modifier.size(14.dp)
        )

        // Beat fraction readout: e.g. "4/4 доль • Закрито" or "2/4 доль • Не вистачає 1/2"
        Text(
            text = "$filledBeatsText/$targetBeats ${strings.beatsUnit} • $statusText",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = statusColor
        )

        // Visual beat progress segments
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .drawBehind {
                    val maxSegments = targetBeats.coerceIn(1, 16)
                    val gap = if (maxSegments > 8) 1.dp.toPx() else 2.dp.toPx()
                    val segW = ((size.width - gap * (maxSegments - 1)) / maxSegments).coerceAtLeast(1.5f)
                    val segmentTicks = bar.targetTicks.toFloat() / maxSegments
                    for (b in 0 until maxSegments) {
                        val beatStart = b * segmentTicks
                        val fillRatio = ((bar.totalTicks - beatStart) / segmentTicks).coerceIn(0f, 1f)
                        val left = b * (segW + gap)
                        drawRect(
                            color = PaperMuted,
                            topLeft = Offset(left, 0f),
                            size = Size(segW, size.height)
                        )
                        if (fillRatio > 0f) {
                            drawRect(
                                color = if (bar.isOverfull) AccentRust else InkBlack,
                                topLeft = Offset(left, 0f),
                                size = Size(segW * fillRatio, size.height)
                            )
                        }
                        drawRect(
                            color = if (bar.isClosed) InkBlack else AccentRust,
                            topLeft = Offset(left, 0f),
                            size = Size(segW, size.height),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }
                }
        )

        Text(
            text = "${bar.totalTicks}/${bar.targetTicks}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = InkMuted
        )

        if (bar.isUnderfull) {
            Box(
                modifier = Modifier
                    .background(InkBlack)
                    .clickable(onClick = onFillRests)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("bar_fill_rests_button_${bar.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.fillRestsButton,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = PaperSurface
                )
            }
        } else if (bar.isOverfull) {
            Box(
                modifier = Modifier
                    .background(AccentRust)
                    .clickable(onClick = onTrimToMeter)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.trimBarButton,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = PaperSurface
                )
            }
        }
    }
}

private data class EventLayout(
    val index: Int,
    val event: TabEvent,
    val startTick: Int,
    val beatIndex: Int,
    val widthDp: Dp
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GuitarProTabStaff(
    bar: TabBar,
    tuning: GuitarTuning,
    selectedEventIndex: Int,
    selectedStringIndex: Int,
    selectedEventRange: IntRange?,
    playingEventIndex: Int,
    onCellClick: (eventIndex: Int, stringIndex: Int) -> Unit,
    onCellLongClick: (eventIndex: Int, stringIndex: Int) -> Unit
) {
    val events = bar.events
    if (events.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    val scrollState = rememberScrollState()
    val tuningColWidth = 18.dp
    val headerGutterWidth = 22.dp
    val stringCount = tuning.stringCount
    val rowHeight = 25.dp
    val staffHeight = rowHeight * stringCount
    val topAnnotHeight = 24.dp
    val stemZoneHeight = 42.dp

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val availableWidth = (maxWidth - headerGutterWidth).coerceAtLeast(180.dp)
        val totalWeight = events.sumOf { it.duration.widthWeight.toDouble() }.toFloat().coerceAtLeast(1f)
        val unitWidth = availableWidth / totalWeight
        val minBaseUnit = 26.dp
        val effectiveUnit = if (unitWidth >= minBaseUnit) unitWidth else minBaseUnit
        val needsHorizontalScroll = unitWidth < minBaseUnit

        val beatTicks = bar.timeSignature.ticksPerBeat.coerceAtLeast(1)
        var runningTick = 0
        val layouts = events.mapIndexed { idx, ev ->
            val start = runningTick
            runningTick += ev.duration.ticks
            EventLayout(
                index = idx,
                event = ev,
                startTick = start,
                beatIndex = start / beatTicks,
                widthDp = (effectiveUnit * ev.duration.widthWeight).coerceAtLeast(24.dp)
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            // Left Tuning Notes & Opening Barline Gutter
            Column(modifier = Modifier.width(headerGutterWidth)) {
                Spacer(modifier = Modifier.height(topAnnotHeight))
                Row(
                    modifier = Modifier
                        .width(headerGutterWidth)
                        .height(staffHeight)
                        .drawBehind {
                            val lineStartX = tuningColWidth.toPx()
                            for (strIdx in 0 until stringCount) {
                                val cy = strIdx * rowHeight.toPx() + rowHeight.toPx() / 2f
                                val lw = (1.0f + strIdx * 0.14f).dp.toPx()
                                drawLine(
                                    color = InkBlack.copy(alpha = 0.72f),
                                    start = Offset(lineStartX, cy),
                                    end = Offset(size.width, cy),
                                    strokeWidth = lw
                                )
                            }
                            val topY = rowHeight.toPx() / 2f
                            val botY = size.height - rowHeight.toPx() / 2f
                            drawLine(
                                color = InkBlack,
                                start = Offset(size.width - 1.dp.toPx(), topY),
                                end = Offset(size.width - 1.dp.toPx(), botY),
                                strokeWidth = 2.dp.toPx()
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.width(tuningColWidth),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        tuning.stringLabels.forEach { label ->
                            Box(
                                modifier = Modifier.height(rowHeight),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = InkBlack,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(stemZoneHeight))
            }

            // Scrollable / Fitted Events Staff + Top Annotations + Bottom Stems/Beams
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(if (needsHorizontalScroll) Modifier.horizontalScroll(scrollState) else Modifier)
            ) {
                val totalEventsWidth = layouts.fold(0.dp) { acc, l -> acc + l.widthDp }

                Column(
                    modifier = Modifier
                        .width(totalEventsWidth)
                        .drawBehind {
                            val xCenters = FloatArray(layouts.size)
                            val xStarts = FloatArray(layouts.size)
                            var curX = 0f
                            layouts.forEachIndexed { i, layout ->
                                val wPx = layout.widthDp.toPx()
                                xStarts[i] = curX
                                xCenters[i] = curX + wPx / 2f
                                curX += wPx
                            }

                            val topY = topAnnotHeight.toPx()
                            val rowHPx = rowHeight.toPx()
                            val staffTopLineY = topY + rowHPx / 2f
                            val staffBotLineY = topY + staffHeight.toPx() - rowHPx / 2f
                            val stemZoneTopY = topY + staffHeight.toPx()

                            drawTopTechniques(layouts, xStarts, xCenters, topY)

                            layouts.forEachIndexed { idx, layout ->
                                if (idx > 0 && layout.startTick % beatTicks == 0) {
                                    drawLine(
                                        color = PaperLine,
                                        start = Offset(xStarts[idx], staffTopLineY),
                                        end = Offset(xStarts[idx], staffBotLineY),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                                    )
                                }
                            }
                            drawLine(
                                color = if (bar.isClosed) InkBlack else AccentRust,
                                start = Offset(size.width - 1.dp.toPx(), staffTopLineY),
                                end = Offset(size.width - 1.dp.toPx(), staffBotLineY),
                                strokeWidth = 2.dp.toPx()
                            )

                            drawStringTechniques(layouts, xCenters, topY, rowHPx, stringCount, textMeasurer)

                            drawRhythmicNotation(
                                layouts = layouts,
                                xCenters = xCenters,
                                stemZoneTopY = stemZoneTopY,
                                playingEventIndex = playingEventIndex,
                                textMeasurer = textMeasurer
                            )
                        }
                ) {
                    // Top annotation row: beat numbers + > accent + PM/LR labels
                    Row(modifier = Modifier.height(topAnnotHeight)) {
                        layouts.forEach { layout ->
                            val isBeatStart = layout.startTick % beatTicks == 0
                            val hasAccent = layout.event.notes.values.any { it.accent }
                            val hasPm = layout.event.notes.values.any { it.palmMute }
                            val hasLr = layout.event.notes.values.any { it.letRing }
                            val isPlayActive = layout.index == playingEventIndex

                            Box(
                                modifier = Modifier
                                    .width(layout.widthDp)
                                    .height(topAnnotHeight)
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    if (isBeatStart) {
                                        Text(
                                            text = ((layout.startTick / beatTicks) + 1).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isPlayActive) AccentRust else InkMuted
                                        )
                                    }
                                    if (hasAccent && !layout.event.isRest) {
                                        Text(
                                            text = ">",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isPlayActive) AccentRust else InkBlack
                                        )
                                    }
                                    if (hasPm && !layout.event.isRest) {
                                        Text(
                                            text = "PM",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 7.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = InkMuted
                                        )
                                    } else if (hasLr && !layout.event.isRest) {
                                        Text(
                                            text = "LR",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 7.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = InkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6-String Staff Columns
                    Row(modifier = Modifier.height(staffHeight)) {
                        layouts.forEach { layout ->
                            val isPlayActive = layout.index == playingEventIndex
                            val isEventSelected = layout.index == selectedEventIndex
                            val isInSelection = selectedEventRange != null && layout.index in selectedEventRange
                            val event = layout.event

                            Box(
                                modifier = Modifier
                                    .width(layout.widthDp)
                                    .height(staffHeight)
                                    .background(
                                        when {
                                            isPlayActive -> PlayheadHighlight.copy(alpha = 0.85f)
                                            isInSelection -> AccentRust.copy(alpha = 0.16f)
                                            isEventSelected -> PlayheadHighlight.copy(alpha = 0.42f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .drawBehind {
                                        for (strIdx in 0 until stringCount) {
                                            val cy = strIdx * rowHeight.toPx() + rowHeight.toPx() / 2f
                                            val lw = (1.0f + strIdx * 0.14f).dp.toPx()
                                            drawLine(
                                                color = InkBlack.copy(alpha = 0.72f),
                                                start = Offset(0f, cy),
                                                end = Offset(size.width, cy),
                                                strokeWidth = lw
                                            )
                                        }
                                        if (isInSelection && selectedEventRange != null) {
                                            val borderW = 1.8.dp.toPx()
                                            drawLine(
                                                color = AccentRust,
                                                start = Offset(0f, 1.dp.toPx()),
                                                end = Offset(size.width, 1.dp.toPx()),
                                                strokeWidth = borderW
                                            )
                                            drawLine(
                                                color = AccentRust,
                                                start = Offset(0f, size.height - 1.dp.toPx()),
                                                end = Offset(size.width, size.height - 1.dp.toPx()),
                                                strokeWidth = borderW
                                            )
                                            if (layout.index == selectedEventRange.first) {
                                                drawLine(
                                                    color = AccentRust,
                                                    start = Offset(1.dp.toPx(), 1.dp.toPx()),
                                                    end = Offset(1.dp.toPx(), size.height - 1.dp.toPx()),
                                                    strokeWidth = borderW
                                                )
                                            }
                                            if (layout.index == selectedEventRange.last) {
                                                drawLine(
                                                    color = AccentRust,
                                                    start = Offset(size.width - 1.dp.toPx(), 1.dp.toPx()),
                                                    end = Offset(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
                                                    strokeWidth = borderW
                                                )
                                            }
                                        }
                                        if (isPlayActive) {
                                            drawRoundRect(
                                                color = AccentRust,
                                                topLeft = Offset(1.5.dp.toPx(), 1.5.dp.toPx()),
                                                size = Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()),
                                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                                style = Stroke(width = 1.8.dp.toPx())
                                            )
                                        }
                                        if (event.shouldDrawRest) {
                                            drawRestSymbol(
                                                duration = event.duration,
                                                center = Offset(size.width / 2f, size.height / 2f),
                                                color = if (isPlayActive) AccentRust else InkBlack
                                            )
                                        }
                                    }
                            ) {
                                Column {
                                    for (strIdx in 0 until stringCount) {
                                        val note = event.notes[strIdx]
                                        val isCellCursor = isEventSelected && strIdx == selectedStringIndex
                                        Box(
                                            modifier = Modifier
                                                .width(layout.widthDp)
                                                .height(rowHeight)
                                                .combinedClickable(
                                                    onClick = { onCellClick(layout.index, strIdx) },
                                                    onLongClick = { onCellLongClick(layout.index, strIdx) }
                                                )
                                                .drawBehind {
                                                    if (isCellCursor) {
                                                        drawRoundRect(
                                                            color = InkBlack,
                                                            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                                                            size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                                                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                                            style = Stroke(width = 1.8.dp.toPx())
                                                        )
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (note != null) {
                                                val rawFret = if (note.deadNote) "x" else note.fret.toString()
                                                val label = when {
                                                    note.harmonic -> "<$rawFret>"
                                                    note.ghostNote -> "($rawFret)"
                                                    else -> rawFret
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .background(
                                                            color = when {
                                                                isPlayActive -> InkBlack
                                                                isCellCursor -> InkBlack
                                                                note.palmMute -> PaperMuted
                                                                else -> PaperSurface
                                                            },
                                                            shape = RoundedCornerShape(2.dp)
                                                        )
                                                        .padding(horizontal = 2.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontSize = if (label.length >= 3) 9.sp else if (label.length == 2) 10.sp else 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (isPlayActive || isCellCursor) PaperSurface else InkBlack
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(stemZoneHeight))
                }
            }
        }
    }
}

private fun DrawScope.drawTopTechniques(
    layouts: List<EventLayout>,
    xStarts: FloatArray,
    xCenters: FloatArray,
    staffTopY: Float
) {
    val bracketY = staffTopY - 14.dp.toPx()

    var i = 0
    while (i < layouts.size) {
        val isPm = !layouts[i].event.isRest && layouts[i].event.notes.values.any { it.palmMute }
        val isLr = !layouts[i].event.isRest && layouts[i].event.notes.values.any { it.letRing }
        if (isPm || isLr) {
            var end = i
            while (end + 1 < layouts.size && !layouts[end + 1].event.isRest) {
                val nextMatch = if (isPm) layouts[end + 1].event.notes.values.any { it.palmMute }
                else layouts[end + 1].event.notes.values.any { it.letRing }
                if (nextMatch) end++ else break
            }
            val startX = xStarts[i] + 3.dp.toPx()
            val endX = xStarts[end] + layouts[end].widthDp.toPx() - 3.dp.toPx()
            drawLine(
                color = InkMuted,
                start = Offset(startX, bracketY),
                end = Offset(endX, bracketY),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
            )
            drawLine(
                color = InkMuted,
                start = Offset(endX, bracketY),
                end = Offset(endX, bracketY + 4.dp.toPx()),
                strokeWidth = 1.2.dp.toPx()
            )
            i = end + 1
        } else {
            i++
        }
    }

    layouts.forEachIndexed { idx, layout ->
        if (!layout.event.isRest && layout.event.notes.values.any { it.vibrato }) {
            val cx = xCenters[idx]
            val vy = staffTopY - 6.dp.toPx()
            val path = Path().apply {
                moveTo(cx - 8.dp.toPx(), vy)
                quadraticTo(cx - 5.dp.toPx(), vy - 3.dp.toPx(), cx - 2.dp.toPx(), vy)
                quadraticTo(cx + 1.dp.toPx(), vy + 3.dp.toPx(), cx + 4.dp.toPx(), vy)
                quadraticTo(cx + 7.dp.toPx(), vy - 3.dp.toPx(), cx + 9.dp.toPx(), vy)
            }
            drawPath(path, InkBlack, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawStringTechniques(
    layouts: List<EventLayout>,
    xCenters: FloatArray,
    staffTopY: Float,
    rowHPx: Float,
    stringCount: Int,
    textMeasurer: TextMeasurer
) {
    val hpStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 8.sp,
        color = InkBlack
    )

    layouts.forEachIndexed { idx, layout ->
        layout.event.notes.forEach { (strIdx, note) ->
            if (strIdx !in 0 until stringCount) return@forEach
            val cy = staffTopY + strIdx * rowHPx + rowHPx / 2f
            val cx = xCenters[idx]

            if (note.hammerPull) {
                val hasNext = idx + 1 < layouts.size
                val endX = if (hasNext) xCenters[idx + 1] - 4.dp.toPx() else cx + 16.dp.toPx()
                val startX = cx + 4.dp.toPx()
                val midX = (startX + endX) / 2f
                val peakY = cy - 13.dp.toPx()

                val arcPath = Path().apply {
                    moveTo(startX, cy - 5.dp.toPx())
                    quadraticTo(midX, peakY, endX, cy - 5.dp.toPx())
                }
                drawPath(arcPath, InkBlack, style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round))

                val nextNote = if (hasNext) layouts[idx + 1].event.notes[strIdx] else null
                val badgeText = when {
                    nextNote != null && !nextNote.deadNote && !note.deadNote && nextNote.fret > note.fret -> "H"
                    nextNote != null && !nextNote.deadNote && !note.deadNote && nextNote.fret < note.fret -> "P"
                    else -> "H/P"
                }
                val measured = textMeasurer.measure(badgeText, hpStyle)
                val padX = 1.5.dp.toPx()
                val badgeW = measured.size.width + padX * 2f
                val badgeH = measured.size.height.toFloat()
                val badgeLeft = midX - badgeW / 2f
                val badgeTop = peakY - badgeH * 0.25f

                drawRoundRect(
                    color = PaperSurface,
                    topLeft = Offset(badgeLeft, badgeTop),
                    size = Size(badgeW, badgeH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(badgeLeft + padX, badgeTop)
                )
            }

            if (note.tie && idx > 0) {
                val prevX = xCenters[idx - 1]
                val tiePath = Path().apply {
                    moveTo(prevX + 4.dp.toPx(), cy + 5.dp.toPx())
                    quadraticTo((prevX + cx) / 2f, cy + 12.dp.toPx(), cx - 4.dp.toPx(), cy + 5.dp.toPx())
                }
                drawPath(tiePath, InkBlack, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
            }

            if (note.slide) {
                drawLine(
                    color = InkBlack,
                    start = Offset(cx + 6.dp.toPx(), cy + 5.dp.toPx()),
                    end = Offset(cx + 12.dp.toPx(), cy - 5.dp.toPx()),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            if (note.bend) {
                val bendPath = Path().apply {
                    moveTo(cx + 6.dp.toPx(), cy + 3.dp.toPx())
                    quadraticTo(cx + 11.dp.toPx(), cy + 2.dp.toPx(), cx + 11.dp.toPx(), cy - 7.dp.toPx())
                }
                drawPath(bendPath, InkBlack, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                drawLine(InkBlack, Offset(cx + 11.dp.toPx(), cy - 7.dp.toPx()), Offset(cx + 8.5.dp.toPx(), cy - 4.dp.toPx()), strokeWidth = 1.3.dp.toPx())
                drawLine(InkBlack, Offset(cx + 11.dp.toPx(), cy - 7.dp.toPx()), Offset(cx + 13.5.dp.toPx(), cy - 4.dp.toPx()), strokeWidth = 1.3.dp.toPx())
            }
        }
    }
}

private fun DrawScope.drawRhythmicNotation(
    layouts: List<EventLayout>,
    xCenters: FloatArray,
    stemZoneTopY: Float,
    playingEventIndex: Int,
    textMeasurer: TextMeasurer
) {
    val stemStartY = stemZoneTopY + 2.dp.toPx()
    val halfStemStartY = stemZoneTopY + 10.dp.toPx()
    val beamBottomY = stemZoneTopY + 26.dp.toPx()
    val secondaryBeamY = stemZoneTopY + 21.dp.toPx()
    val tertiaryBeamY = stemZoneTopY + 16.dp.toPx()
    val stemWidth = 1.7.dp.toPx()
    val beamThickness = 2.6.dp.toPx()

    // Group beamable non-rest notes by beatIndex & triplet status
    val beamGroups = mutableListOf<List<Int>>()
    var curGroup = mutableListOf<Int>()
    for (i in layouts.indices) {
        val layout = layouts[i]
        val dur = layout.event.duration
        val beamable = !layout.event.isRest && dur.base.beamCount > 0
        if (!beamable) {
            if (curGroup.isNotEmpty()) {
                beamGroups.add(curGroup)
                curGroup = mutableListOf()
            }
        } else {
            if (curGroup.isEmpty()) {
                curGroup.add(i)
            } else {
                val prev = layouts[curGroup.last()]
                val sameBeat = prev.beatIndex == layout.beatIndex
                val sameTriplet = prev.event.duration.isTriplet == dur.isTriplet
                if (sameBeat && sameTriplet) {
                    curGroup.add(i)
                } else {
                    beamGroups.add(curGroup)
                    curGroup = mutableListOf(i)
                }
            }
        }
    }
    if (curGroup.isNotEmpty()) {
        beamGroups.add(curGroup)
    }

    val beamedIndices = beamGroups.filter { it.size >= 2 }.flatten().toSet()

    layouts.forEachIndexed { i, layout ->
        val ev = layout.event
        val dur = ev.duration
        val base = dur.base
        val cx = xCenters[i]
        val inkColor = if (i == playingEventIndex) AccentRust else InkBlack

        if (!ev.isRest) {
            when {
                !base.hasStem -> {
                    drawOval(
                        color = inkColor,
                        topLeft = Offset(cx - 5.dp.toPx(), stemStartY + 5.dp.toPx()),
                        size = Size(10.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.7.dp.toPx())
                    )
                }
                base.isHalfStem -> {
                    drawLine(
                        color = inkColor,
                        start = Offset(cx, halfStemStartY),
                        end = Offset(cx, beamBottomY),
                        strokeWidth = stemWidth,
                        cap = StrokeCap.Round
                    )
                }
                else -> {
                    drawLine(
                        color = inkColor,
                        start = Offset(cx, stemStartY),
                        end = Offset(cx, beamBottomY),
                        strokeWidth = stemWidth,
                        cap = StrokeCap.Round
                    )
                    if (base.beamCount >= 1 && i !in beamedIndices) {
                        drawStemFlag(cx, beamBottomY, base.beamCount, inkColor)
                    }
                }
            }

            if (dur.isDotted) {
                drawCircle(
                    color = inkColor,
                    radius = 2.1.dp.toPx(),
                    center = Offset(cx + 5.dp.toPx(), beamBottomY - 3.dp.toPx())
                )
            }
        }
    }

    // Draw primary (1/8), secondary (1/16), and tertiary (1/32) beams
    for (group in beamGroups) {
        if (group.size < 2) continue
        val x1 = xCenters[group.first()]
        val x2 = xCenters[group.last()]

        drawLine(
            color = InkBlack,
            start = Offset(x1, beamBottomY),
            end = Offset(x2, beamBottomY),
            strokeWidth = beamThickness,
            cap = StrokeCap.Butt
        )

        drawSubBeamLevel(layouts, group, xCenters, minBeamLevel = 2, beamY = secondaryBeamY, thickness = beamThickness)
        drawSubBeamLevel(layouts, group, xCenters, minBeamLevel = 3, beamY = tertiaryBeamY, thickness = beamThickness)
    }

    // Draw crisp "3" triplet brackets over any consecutive triplet events (notes OR rests!)
    var tIdx = 0
    while (tIdx < layouts.size) {
        if (layouts[tIdx].event.duration.isTriplet) {
            var endIdx = tIdx
            val targetBase = layouts[tIdx].event.duration.base
            val targetBeat = layouts[tIdx].beatIndex
            while (endIdx + 1 < layouts.size &&
                layouts[endIdx + 1].event.duration.isTriplet &&
                layouts[endIdx + 1].event.duration.base == targetBase &&
                layouts[endIdx + 1].beatIndex == targetBeat &&
                (endIdx - tIdx + 1) < 3
            ) {
                endIdx++
            }

            val bracketY = beamBottomY + 8.dp.toPx()
            val x1 = xCenters[tIdx] - (if (tIdx == endIdx) 6.dp.toPx() else 0f)
            val x2 = xCenters[endIdx] + (if (tIdx == endIdx) 6.dp.toPx() else 0f)
            val midX = (x1 + x2) / 2f

            drawLine(InkMuted, Offset(x1, bracketY - 3.dp.toPx()), Offset(x1, bracketY), strokeWidth = 1.1.dp.toPx())
            drawLine(InkMuted, Offset(x2, bracketY - 3.dp.toPx()), Offset(x2, bracketY), strokeWidth = 1.1.dp.toPx())
            drawLine(InkMuted, Offset(x1, bracketY), Offset((midX - 6.dp.toPx()).coerceAtLeast(x1), bracketY), strokeWidth = 1.1.dp.toPx())
            drawLine(InkMuted, Offset((midX + 6.dp.toPx()).coerceAtMost(x2), bracketY), Offset(x2, bracketY), strokeWidth = 1.1.dp.toPx())

            val measured = textMeasurer.measure(
                text = "3",
                style = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = InkBlack
                )
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    midX - measured.size.width / 2f,
                    bracketY - measured.size.height / 2f
                )
            )
            tIdx = endIdx + 1
        } else {
            tIdx++
        }
    }
}

private fun DrawScope.drawSubBeamLevel(
    layouts: List<EventLayout>,
    group: List<Int>,
    xCenters: FloatArray,
    minBeamLevel: Int,
    beamY: Float,
    thickness: Float
) {
    var k = 0
    while (k < group.size) {
        val idx = group[k]
        if (layouts[idx].event.duration.base.beamCount >= minBeamLevel) {
            var runEnd = k
            while (runEnd + 1 < group.size && layouts[group[runEnd + 1]].event.duration.base.beamCount >= minBeamLevel) {
                runEnd++
            }
            if (runEnd > k) {
                drawLine(
                    color = InkBlack,
                    start = Offset(xCenters[group[k]], beamY),
                    end = Offset(xCenters[group[runEnd]], beamY),
                    strokeWidth = thickness,
                    cap = StrokeCap.Butt
                )
            } else {
                val stubDir = if (k < group.lastIndex) 1f else -1f
                drawLine(
                    color = InkBlack,
                    start = Offset(xCenters[idx], beamY),
                    end = Offset(xCenters[idx] + stubDir * 7.dp.toPx(), beamY),
                    strokeWidth = thickness,
                    cap = StrokeCap.Butt
                )
            }
            k = runEnd + 1
        } else {
            k++
        }
    }
}

private fun DrawScope.drawStemFlag(cx: Float, bottomY: Float, flagCount: Int, color: Color) {
    for (f in 0 until flagCount) {
        val yBase = bottomY - f * 4.5.dp.toPx()
        val path = Path().apply {
            moveTo(cx, yBase)
            quadraticTo(
                cx + 7.dp.toPx(),
                yBase - 2.5.dp.toPx(),
                cx + 5.dp.toPx(),
                yBase - 8.dp.toPx()
            )
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawRestSymbol(duration: NoteDuration, center: Offset, color: Color) {
    val bgW = if (duration.isDotted) 20.dp.toPx() else 14.dp.toPx()
    val bgH = 22.dp.toPx()
    val glyphCenterX = if (duration.isDotted) center.x - 2.dp.toPx() else center.x
    drawRoundRect(
        color = PaperSurface,
        topLeft = Offset(center.x - bgW / 2f, center.y - bgH / 2f),
        size = Size(bgW, bgH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )

    when (duration.base) {
        BaseDuration.WHOLE -> {
            val lineY = center.y - 2.dp.toPx()
            drawLine(color, Offset(glyphCenterX - 7.dp.toPx(), lineY), Offset(glyphCenterX + 7.dp.toPx(), lineY), strokeWidth = 1.3.dp.toPx())
            drawRect(color = color, topLeft = Offset(glyphCenterX - 5.dp.toPx(), lineY), size = Size(10.dp.toPx(), 4.5.dp.toPx()))
        }
        BaseDuration.HALF -> {
            val lineY = center.y + 2.5.dp.toPx()
            drawLine(color, Offset(glyphCenterX - 7.dp.toPx(), lineY), Offset(glyphCenterX + 7.dp.toPx(), lineY), strokeWidth = 1.3.dp.toPx())
            drawRect(color = color, topLeft = Offset(glyphCenterX - 5.dp.toPx(), lineY - 4.5.dp.toPx()), size = Size(10.dp.toPx(), 4.5.dp.toPx()))
        }
        BaseDuration.QUARTER -> {
            val path = Path().apply {
                moveTo(glyphCenterX - 2.dp.toPx(), center.y - 8.dp.toPx())
                lineTo(glyphCenterX + 3.dp.toPx(), center.y - 3.dp.toPx())
                lineTo(glyphCenterX - 2.5.dp.toPx(), center.y + 1.dp.toPx())
                lineTo(glyphCenterX + 2.5.dp.toPx(), center.y + 5.dp.toPx())
                quadraticTo(glyphCenterX - 2.5.dp.toPx(), center.y + 6.5.dp.toPx(), glyphCenterX - 0.5.dp.toPx(), center.y + 9.5.dp.toPx())
            }
            drawPath(path = path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        BaseDuration.EIGHTH -> {
            drawLine(color, Offset(glyphCenterX + 3.dp.toPx(), center.y - 6.dp.toPx()), Offset(glyphCenterX - 2.5.dp.toPx(), center.y + 8.dp.toPx()), strokeWidth = 1.7.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(color, radius = 2.2.dp.toPx(), center = Offset(glyphCenterX - 2.dp.toPx(), center.y - 4.dp.toPx()))
            drawLine(color, Offset(glyphCenterX - 1.dp.toPx(), center.y - 3.dp.toPx()), Offset(glyphCenterX + 3.dp.toPx(), center.y - 6.dp.toPx()), strokeWidth = 1.6.dp.toPx())
        }
        BaseDuration.SIXTEENTH -> {
            drawLine(color, Offset(glyphCenterX + 3.dp.toPx(), center.y - 7.dp.toPx()), Offset(glyphCenterX - 2.5.dp.toPx(), center.y + 8.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(color, radius = 2.dp.toPx(), center = Offset(glyphCenterX - 2.dp.toPx(), center.y - 5.dp.toPx()))
            drawCircle(color, radius = 2.dp.toPx(), center = Offset(glyphCenterX - 3.dp.toPx(), center.y + 0.5.dp.toPx()))
            drawLine(color, Offset(glyphCenterX - 1.dp.toPx(), center.y - 4.dp.toPx()), Offset(glyphCenterX + 3.dp.toPx(), center.y - 7.dp.toPx()), strokeWidth = 1.5.dp.toPx())
            drawLine(color, Offset(glyphCenterX - 2.dp.toPx(), center.y + 1.5.dp.toPx()), Offset(glyphCenterX + 2.dp.toPx(), center.y - 1.dp.toPx()), strokeWidth = 1.5.dp.toPx())
        }
        BaseDuration.THIRTY_SECOND -> {
            drawLine(color, Offset(glyphCenterX + 3.5.dp.toPx(), center.y - 8.dp.toPx()), Offset(glyphCenterX - 3.dp.toPx(), center.y + 9.dp.toPx()), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
            for (k in 0 until 3) {
                val y = center.y - 6.dp.toPx() + k * 4.5.dp.toPx()
                drawCircle(color, radius = 1.7.dp.toPx(), center = Offset(glyphCenterX - 2.dp.toPx() - k * 0.5.dp.toPx(), y))
                drawLine(color, Offset(glyphCenterX - 1.dp.toPx() - k * 0.5.dp.toPx(), y + 1.dp.toPx()), Offset(glyphCenterX + 3.dp.toPx() - k * 0.5.dp.toPx(), y - 2.dp.toPx()), strokeWidth = 1.4.dp.toPx())
            }
        }
    }

    if (duration.isDotted) {
        drawCircle(
            color = color,
            radius = 1.9.dp.toPx(),
            center = Offset(glyphCenterX + 7.5.dp.toPx(), center.y - 1.dp.toPx())
        )
    }
}

