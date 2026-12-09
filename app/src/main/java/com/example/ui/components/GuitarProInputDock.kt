package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.HighlightAlt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BaseDuration
import com.example.model.NoteDuration
import com.example.model.TabNote
import com.example.model.TechniqueType
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AccentRust
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.PaperSurface

@Composable
fun GuitarProInputDock(
    activeDuration: NoteDuration,
    currentNote: TabNote?,
    isPlaying: Boolean,
    isSelecting: Boolean,
    selectedCount: Int,
    clipboardCount: Int,
    strings: AppStrings,
    onTogglePlay: () -> Unit,
    onMoveHorizontal: (Int) -> Unit,
    onMoveVertical: (Int) -> Unit,
    onInsertSlot: () -> Unit,
    onRemoveSlot: () -> Unit,
    onToggleSelecting: () -> Unit,
    onCopyNotes: () -> Unit,
    onPasteNotes: () -> Unit,
    onSelectBaseDuration: (BaseDuration) -> Unit,
    onToggleDotted: () -> Unit,
    onToggleTriplet: () -> Unit,
    onToggleTechnique: (TechniqueType) -> Unit,
    onEnterFretDigit: (Int) -> Unit,
    onMakeRest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(PaperBackground)
            .sketchyBorder(doubleStroke = false)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: 8 symmetrical equal-width, equal-height (34.dp) action & navigation buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SketchyButton(
                onClick = onTogglePlay,
                inverted = true,
                minHeight = 34.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = if (isPlaying) strings.stop else strings.play }
                    .testTag("play_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (isPlaying) AccentRust else PaperSurface,
                    modifier = Modifier.size(18.dp)
                )
            }

            SmallDockIconButton(
                onClick = { onMoveHorizontal(-1) },
                contentDescription = strings.prevNoteDesc,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cursor_left_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = InkBlack, modifier = Modifier.size(18.dp))
            }

            SmallDockIconButton(
                onClick = { onMoveVertical(-1) },
                contentDescription = strings.stringUpDesc,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.KeyboardArrowUp, null, tint = InkBlack, modifier = Modifier.size(18.dp))
            }

            SmallDockIconButton(
                onClick = { onMoveVertical(1) },
                contentDescription = strings.stringDownDesc,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = InkBlack, modifier = Modifier.size(18.dp))
            }

            SmallDockIconButton(
                onClick = { onMoveHorizontal(1) },
                contentDescription = strings.nextNoteDesc,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cursor_right_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = InkBlack, modifier = Modifier.size(18.dp))
            }

            SketchyButton(
                onClick = onInsertSlot,
                minHeight = 34.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = strings.addSlotButton }
                    .testTag("insert_slot_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = InkBlack
                    )
                    QuarterNoteGlyph(color = InkBlack)
                }
            }

            SketchyButton(
                onClick = onRemoveSlot,
                minHeight = 34.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = strings.removeSlotButton }
                    .testTag("remove_slot_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = InkBlack
                    )
                    QuarterNoteGlyph(color = InkBlack)
                }
            }

            SketchyButton(
                onClick = onMakeRest,
                minHeight = 34.dp,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = strings.restButton }
                    .testTag("rest_button")
            ) {
                QuarterRestGlyph(color = InkBlack)
            }
        }

        // Row 2: 3 symmetrical equal-width selection & clipboard buttons (32.dp height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SketchyButton(
                onClick = onToggleSelecting,
                inverted = isSelecting,
                minHeight = 32.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("select_notes_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.HighlightAlt,
                        contentDescription = null,
                        tint = if (isSelecting) PaperSurface else InkBlack,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (isSelecting) strings.selectingBadge(selectedCount) else strings.selectNotesButton,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = if (isSelecting) PaperSurface else InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SketchyButton(
                onClick = onCopyNotes,
                minHeight = 32.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("copy_notes_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = strings.copyNotesButton(selectedCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = InkBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SketchyButton(
                onClick = onPasteNotes,
                enabled = clipboardCount > 0,
                minHeight = 32.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("paste_notes_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentPaste,
                        contentDescription = null,
                        tint = if (clipboardCount > 0) InkBlack else InkMuted,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = strings.pasteNotesButton(clipboardCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = if (clipboardCount > 0) InkBlack else InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Row 3: 8 equal-width, equal-height (32.dp) duration & modifier buttons aligning with Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            BaseDuration.entries.forEach { base ->
                val selected = activeDuration.base == base
                DockChip(
                    label = base.label,
                    selected = selected,
                    horizontalPadding = 1.dp,
                    onClick = { onSelectBaseDuration(base) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dur_${base.name.lowercase()}")
                )
            }
            DockChip(
                label = "•",
                selected = activeDuration.isDotted,
                enabled = true,
                horizontalPadding = 1.dp,
                onClick = onToggleDotted,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dur_dotted")
            )
            DockChip(
                label = "3",
                selected = activeDuration.isTriplet,
                enabled = true,
                horizontalPadding = 1.dp,
                onClick = onToggleTriplet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dur_triplet")
            )
        }

        // Row 4: Guitar Pro Playing Techniques with uniform min-width & 32.dp height
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(TechniqueType.entries) { tech ->
                val isActive = currentNote?.hasTechnique(tech) == true
                if (tech == TechniqueType.HAMMER_PULL) {
                    LegatoDockChip(
                        selected = isActive,
                        onClick = { onToggleTechnique(tech) },
                        modifier = Modifier
                            .widthIn(min = 42.dp)
                            .testTag("tech_${tech.name.lowercase()}")
                    )
                } else {
                    DockChip(
                        label = tech.shortLabel,
                        selected = isActive,
                        onClick = { onToggleTechnique(tech) },
                        horizontalPadding = 8.dp,
                        modifier = Modifier
                            .widthIn(min = 42.dp)
                            .testTag("tech_${tech.name.lowercase()}")
                    )
                }
            }
        }

        // Row 4: Fast 0..9 Fret Keypad
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (digit in 0..9) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .testTag("fret_key_$digit")
                        .background(PaperSurface)
                        .sketchyBorder(doubleStroke = false)
                        .clickable { onEnterFretDigit(digit) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = digit.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = InkBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun DockChip(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    horizontalPadding: androidx.compose.ui.unit.Dp = 2.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .background(
                when {
                    !enabled -> PaperBackground
                    selected -> InkBlack
                    else -> PaperSurface
                }
            )
            .sketchyBorder(
                strokeColor = if (enabled) InkBlack else InkMuted,
                doubleStroke = false
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = when {
                !enabled -> InkMuted
                selected -> PaperSurface
                else -> InkBlack
            },
            maxLines = 1
        )
    }
}

@Composable
private fun LegatoDockChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fgColor = if (selected) PaperSurface else InkBlack
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .background(if (selected) InkBlack else PaperSurface)
            .sketchyBorder(strokeColor = InkBlack, doubleStroke = false)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier
                .width(24.dp)
                .height(7.dp)
        ) {
            val path = Path().apply {
                moveTo(1.dp.toPx(), size.height - 0.5.dp.toPx())
                quadraticTo(size.width / 2f, -2.5.dp.toPx(), size.width - 1.dp.toPx(), size.height - 0.5.dp.toPx())
            }
            drawPath(
                path = path,
                color = fgColor,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Text(
            text = "H/P",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 9.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold
            ),
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
private fun QuarterNoteGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .width(10.dp)
            .height(17.dp)
    ) {
        val headW = 6.8.dp.toPx()
        val headH = 5.0.dp.toPx()
        val headCenter = Offset(headW / 2f + 0.4.dp.toPx(), size.height - headH / 2f - 0.6.dp.toPx())
        rotate(degrees = -22f, pivot = headCenter) {
            drawOval(
                color = color,
                topLeft = Offset(headCenter.x - headW / 2f, headCenter.y - headH / 2f),
                size = Size(headW, headH)
            )
        }
        val stemX = headCenter.x + headW / 2f - 0.8.dp.toPx()
        drawLine(
            color = color,
            start = Offset(stemX, headCenter.y - 0.5.dp.toPx()),
            end = Offset(stemX, 1.2.dp.toPx()),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun QuarterRestGlyph(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .width(11.dp)
            .height(18.dp)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path().apply {
            moveTo(cx - 2.0.dp.toPx(), cy - 7.0.dp.toPx())
            lineTo(cx + 2.8.dp.toPx(), cy - 2.4.dp.toPx())
            lineTo(cx - 2.3.dp.toPx(), cy + 1.2.dp.toPx())
            lineTo(cx + 2.4.dp.toPx(), cy + 4.8.dp.toPx())
            quadraticTo(cx - 2.2.dp.toPx(), cy + 6.2.dp.toPx(), cx - 0.3.dp.toPx(), cy + 8.5.dp.toPx())
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun SmallDockIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .semantics { this.contentDescription = contentDescription }
            .background(PaperSurface)
            .sketchyBorder(doubleStroke = false)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
