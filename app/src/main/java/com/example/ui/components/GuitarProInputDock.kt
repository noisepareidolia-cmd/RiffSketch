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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BaseDuration
import com.example.model.NoteDuration
import com.example.model.TabNote
import com.example.model.TechniqueType
import com.example.ui.strings.AppStrings
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.PaperSurface

@Composable
fun GuitarProInputDock(
    barNumber: Int,
    stringLabel: String,
    activeDuration: NoteDuration,
    currentNote: TabNote?,
    strings: AppStrings,
    onMoveHorizontal: (Int) -> Unit,
    onMoveVertical: (Int) -> Unit,
    onInsertSlot: () -> Unit,
    onRemoveSlot: () -> Unit,
    onSelectBaseDuration: (BaseDuration) -> Unit,
    onToggleDotted: () -> Unit,
    onToggleTriplet: () -> Unit,
    onToggleTechnique: (TechniqueType) -> Unit,
    onEnterFretDigit: (Int) -> Unit,
    onClearString: () -> Unit,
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
        // Row 1: Cursor badge + D-pad + Add/Remove Slot + Rest + Clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .background(InkBlack)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Т$barNumber•$stringLabel ${activeDuration.label}",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                    color = PaperSurface,
                    maxLines = 1
                )
            }

            SmallDockIconButton(
                onClick = { onMoveHorizontal(-1) },
                contentDescription = strings.prevNoteDesc,
                modifier = Modifier.testTag("cursor_left_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = InkBlack, modifier = Modifier.size(17.dp))
            }

            SmallDockIconButton(
                onClick = { onMoveVertical(-1) },
                contentDescription = strings.stringUpDesc
            ) {
                Icon(Icons.Filled.KeyboardArrowUp, null, tint = InkBlack, modifier = Modifier.size(17.dp))
            }

            SmallDockIconButton(
                onClick = { onMoveVertical(1) },
                contentDescription = strings.stringDownDesc
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = InkBlack, modifier = Modifier.size(17.dp))
            }

            SmallDockIconButton(
                onClick = { onMoveHorizontal(1) },
                contentDescription = strings.nextNoteDesc,
                modifier = Modifier.testTag("cursor_right_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = InkBlack, modifier = Modifier.size(17.dp))
            }

            Spacer(modifier = Modifier.weight(1f))

            SketchyButton(
                onClick = onInsertSlot,
                minHeight = 32.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.testTag("insert_slot_button")
            ) {
                Text(
                    text = strings.addSlotButton,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = InkBlack
                )
            }

            SketchyButton(
                onClick = onRemoveSlot,
                minHeight = 32.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.testTag("remove_slot_button")
            ) {
                Text(
                    text = strings.removeSlotButton,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = InkBlack
                )
            }

            SketchyButton(
                onClick = onMakeRest,
                minHeight = 32.dp,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.testTag("rest_button")
            ) {
                Text(
                    text = strings.restButton,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = InkBlack
                )
            }

            SmallDockIconButton(
                onClick = onClearString,
                contentDescription = strings.deleteNoteDesc,
                modifier = Modifier.testTag("clear_note_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = InkBlack, modifier = Modifier.size(15.dp))
            }
        }

        // Row 2: All 6 durations + Dot (•) + Triplet (3) ALWAYS visible on screen (no scroll hiding!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            BaseDuration.entries.forEach { base ->
                val selected = activeDuration.base == base
                DockChip(
                    label = base.label,
                    selected = selected,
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
                onClick = onToggleDotted,
                modifier = Modifier
                    .weight(0.78f)
                    .testTag("dur_dotted")
            )
            DockChip(
                label = "3",
                selected = activeDuration.isTriplet,
                enabled = true,
                onClick = onToggleTriplet,
                modifier = Modifier
                    .weight(0.78f)
                    .testTag("dur_triplet")
            )
        }

        // Row 3: Guitar Pro Playing Techniques
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(TechniqueType.entries) { tech ->
                val isActive = currentNote?.hasTechnique(tech) == true
                if (tech == TechniqueType.HAMMER_PULL) {
                    LegatoDockChip(
                        selected = isActive,
                        onClick = { onToggleTechnique(tech) },
                        modifier = Modifier.testTag("tech_${tech.name.lowercase()}")
                    )
                } else {
                    DockChip(
                        label = tech.shortLabel,
                        selected = isActive,
                        onClick = { onToggleTechnique(tech) },
                        horizontalPadding = 9.dp,
                        modifier = Modifier.testTag("tech_${tech.name.lowercase()}")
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
            .height(30.dp)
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
            .height(30.dp)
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
private fun SmallDockIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .background(PaperSurface)
            .sketchyBorder(doubleStroke = false)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
