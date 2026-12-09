package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkHatch
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.PaperLine
import com.example.ui.theme.PaperMuted
import com.example.ui.theme.PaperSurface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Draws a hand-inked rectangular border with subtle corner overhangs and secondary sketch stroke.
 */
fun Modifier.sketchyBorder(
    strokeColor: Color = InkBlack,
    strokeWidth: Dp = 1.6.dp,
    overhang: Dp = 2.8.dp,
    doubleStroke: Boolean = true
): Modifier = drawBehind {
    val sw = strokeWidth.toPx()
    val ov = overhang.toPx()
    val w = size.width
    val h = size.height

    // Primary ink frame with classic architectural/sketch corner overhangs
    drawLine(strokeColor, Offset(-ov, 0f), Offset(w + ov, 0f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(strokeColor, Offset(-ov, h), Offset(w + ov, h), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(strokeColor, Offset(0f, -ov), Offset(0f, h + ov), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(strokeColor, Offset(w, -ov), Offset(w, h + ov), strokeWidth = sw, cap = StrokeCap.Round)

    if (doubleStroke) {
        val thin = sw * 0.42f
        val d = 1.6.dp.toPx()
        val subColor = strokeColor.copy(alpha = 0.48f)
        drawLine(subColor, Offset(d, d), Offset(w - d, d * 0.8f), strokeWidth = thin)
        drawLine(subColor, Offset(d, h - d), Offset(w - d, h - d * 0.8f), strokeWidth = thin)
        drawLine(subColor, Offset(w - d, d), Offset(w - d * 0.8f, h - d), strokeWidth = thin)
    }
}

fun Modifier.diagonalHatch(
    hatchColor: Color = InkHatch,
    spacing: Dp = 6.dp
): Modifier = drawBehind {
    val step = spacing.toPx()
    val w = size.width
    val h = size.height
    var x = -h
    while (x < w + h) {
        drawLine(
            color = hatchColor.copy(alpha = 0.55f),
            start = Offset(x, h),
            end = Offset(x + h, 0f),
            strokeWidth = 1.dp.toPx()
        )
        x += step
    }
}

@Composable
fun NotebookPaperCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PaperBackground)
            .drawBehind {
                val lineSpacing = 26.dp.toPx()
                var y = lineSpacing
                while (y < size.height) {
                    drawLine(
                        color = PaperLine,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += lineSpacing
                }
            },
        content = content
    )
}

@Composable
fun SketchyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    inverted: Boolean = false,
    hatched: Boolean = false,
    enabled: Boolean = true,
    minHeight: Dp = 44.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    content: @Composable () -> Unit
) {
    val bgColor = when {
        !enabled -> PaperMuted
        inverted -> InkBlack
        else -> PaperSurface
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(minHeight)
            .background(bgColor)
            .then(if (hatched && !inverted) Modifier.diagonalHatch() else Modifier)
            .sketchyBorder(doubleStroke = !inverted)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = if (inverted) PaperSurface else InkBlack),
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun SketchyBpmSlider(
    bpm: Int,
    onBpmChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minBpm: Int = 50,
    maxBpm: Int = 300
) {
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val fraction = ((bpm - minBpm).toFloat() / (maxBpm - minBpm)).coerceIn(0f, 1f)

    fun updateFromX(x: Float) {
        val ratio = (x / trackWidthPx).coerceIn(0f, 1f)
        val newBpm = (minBpm + ratio * (maxBpm - minBpm)).roundToInt()
        onBpmChange(newBpm)
    }

    Box(
        modifier = modifier
            .height(36.dp)
            .semantics { contentDescription = "Темп $bpm BPM" }
            .pointerInput(minBpm, maxBpm) {
                detectTapGestures { offset ->
                    trackWidthPx = size.width.toFloat().coerceAtLeast(1f)
                    updateFromX(offset.x)
                }
            }
            .pointerInput(minBpm, maxBpm) {
                detectDragGestures { change, _ ->
                    change.consume()
                    trackWidthPx = size.width.toFloat().coerceAtLeast(1f)
                    updateFromX(change.position.x)
                }
            }
            .drawBehind {
                trackWidthPx = size.width.coerceAtLeast(1f)
                val cy = size.height / 2f
                val trackH = 14.dp.toPx()
                val thumbW = 9.dp.toPx()
                val thumbH = 26.dp.toPx()
                val usableW = (size.width - thumbW).coerceAtLeast(1f)
                val thumbX = thumbW / 2f + fraction * usableW

                // Outer track
                drawRoundRect(
                    color = PaperMuted,
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = InkBlack,
                    topLeft = Offset(0f, cy - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Active fill up to thumb
                if (thumbX > 2f) {
                    drawRoundRect(
                        color = InkBlack.copy(alpha = 0.16f),
                        topLeft = Offset(1.dp.toPx(), cy - trackH / 2f + 1.dp.toPx()),
                        size = Size((thumbX - 1.dp.toPx()).coerceAtLeast(0f), trackH - 2.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }

                // Vertical capsule thumb matching screenshot
                drawRoundRect(
                    color = InkBlack,
                    topLeft = Offset(thumbX - thumbW / 2f, cy - thumbH / 2f),
                    size = Size(thumbW, thumbH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )

                // Small dot at end of track
                drawCircle(
                    color = InkBlack,
                    radius = 2.dp.toPx(),
                    center = Offset(size.width - 7.dp.toPx(), cy)
                )
            }
    )
}

@Composable
fun SketchyRotaryKnobCard(
    title: String,
    valuePercent: Int,
    isMuted: Boolean,
    onValueChange: (Int) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(PaperSurface)
            .sketchyBorder(doubleStroke = true)
    ) {
        // Black header bar with speaker icon and title
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .background(if (isMuted) InkMuted else InkBlack)
                .clickable(onClick = onToggleMute)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isMuted) "$title отключено" else "$title включено",
                tint = PaperSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = PaperSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Rotary dial + percentage display
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            SketchyKnobDial(
                valuePercent = valuePercent,
                isMuted = isMuted,
                label = title,
                onValueChange = onValueChange,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isMuted) "MUTE" else "$valuePercent%",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
                color = if (isMuted) InkMuted else InkBlack
            )
        }
    }
}

@Composable
fun SketchyKnobDial(
    valuePercent: Int,
    isMuted: Boolean,
    label: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentValue by remember(valuePercent) { mutableFloatStateOf(valuePercent.toFloat()) }

    Box(
        modifier = modifier
            .semantics { contentDescription = "$label $valuePercent процентов" }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = (-dragAmount.y + dragAmount.x) * 0.65f
                    currentValue = (currentValue + delta).coerceIn(0f, 100f)
                    onValueChange(currentValue.roundToInt())
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onValueChange(75) }
                )
            }
            .drawBehind {
                val r = size.minDimension / 2f - 4.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                val dialColor = if (isMuted) InkMuted else InkBlack

                // Tick marks from 135 deg to 405 deg
                val tickCount = 9
                for (i in 0 until tickCount) {
                    val frac = i / (tickCount - 1).toFloat()
                    val angleDeg = 135f + frac * 270f
                    val rad = angleDeg * PI.toFloat() / 180f
                    val innerR = r + 1.5.dp.toPx()
                    val outerR = r + 4.5.dp.toPx()
                    drawLine(
                        color = dialColor,
                        start = Offset(center.x + cos(rad) * innerR, center.y + sin(rad) * innerR),
                        end = Offset(center.x + cos(rad) * outerR, center.y + sin(rad) * outerR),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Double sketch ring
                drawCircle(
                    color = PaperBackground,
                    radius = r,
                    center = center
                )
                drawCircle(
                    color = dialColor,
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.8.dp.toPx())
                )
                drawCircle(
                    color = dialColor.copy(alpha = 0.55f),
                    radius = r - 3.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Pointer needle
                val angleDeg = 135f + (valuePercent / 100f) * 270f
                val rad = angleDeg * PI.toFloat() / 180f
                val needleStart = Offset(center.x + cos(rad) * 3.dp.toPx(), center.y + sin(rad) * 3.dp.toPx())
                val needleEnd = Offset(center.x + cos(rad) * (r - 4.dp.toPx()), center.y + sin(rad) * (r - 4.dp.toPx()))
                drawLine(
                    color = dialColor,
                    start = needleStart,
                    end = needleEnd,
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = dialColor,
                    radius = 2.5.dp.toPx(),
                    center = center
                )
            }
    )
}

@Composable
fun <T> SketchyDropdownBox(
    selectedLabel: String,
    items: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    inverted: Boolean = false,
    height: Dp = 34.dp,
    leadingText: String? = null
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .height(height)
                .background(if (inverted) InkBlack else PaperSurface)
                .sketchyBorder(doubleStroke = false)
                .clickable { expanded = true }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                if (leadingText != null) {
                    Text(
                        text = leadingText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (inverted) PaperSurface else InkBlack
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (inverted) PaperSurface else InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Filled.ArrowDropDown,
                contentDescription = "Выбрать",
                tint = if (inverted) PaperSurface else InkBlack,
                modifier = Modifier.size(18.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(PaperSurface)
                .sketchyBorder(doubleStroke = false)
        ) {
            items.forEachIndexed { idx, (item, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (label == selectedLabel) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = InkBlack
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(item)
                    }
                )
                if (idx < items.lastIndex) {
                    HorizontalDivider(color = PaperLine, thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
fun SketchyLanguageToggle(
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .background(PaperSurface)
            .sketchyBorder(doubleStroke = false),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEachIndexed { idx, lang ->
            val selected = language == lang
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .fillMaxHeight()
                    .widthIn(min = 32.dp)
                    .background(if (selected) InkBlack else PaperSurface)
                    .clickable(role = Role.Button) { onSelectLanguage(lang) }
                    .padding(horizontal = 6.dp)
                    .testTag("language_option_${lang.shortCode.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lang.shortCode,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (selected) PaperSurface else InkBlack,
                    maxLines = 1
                )
            }
            if (idx == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(1.2.dp)
                        .background(InkBlack)
                )
            }
        }
    }
}

