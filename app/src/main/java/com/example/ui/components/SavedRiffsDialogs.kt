package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.SavedRiffSummary
import com.example.ui.strings.AppStrings
import com.example.ui.theme.AccentRust
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PaperBackground
import com.example.ui.theme.PaperSurface
import com.example.ui.theme.PlayheadHighlight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveRiffDialog(
    initialTitle: String,
    isUpdatingExisting: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (title: String, saveAsNew: Boolean) -> Unit
) {
    var titleText by remember(initialTitle) { mutableStateOf(initialTitle) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaperSurface)
                .sketchyBorder(doubleStroke = true)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.saveDialogTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkBlack
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                        .background(PaperSurface)
                        .sketchyBorder(doubleStroke = false)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, strings.cancelButton, tint = InkBlack, modifier = Modifier.size(16.dp))
                }
            }

            OutlinedTextField(
                value = titleText,
                onValueChange = { if (it.length <= 40) titleText = it },
                singleLine = true,
                label = {
                    Text(
                        text = strings.riffTitleLabel,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = InkBlack,
                    unfocusedBorderColor = InkMuted,
                    focusedLabelColor = InkBlack,
                    unfocusedLabelColor = InkMuted,
                    cursorColor = InkBlack,
                    focusedTextColor = InkBlack,
                    unfocusedTextColor = InkBlack,
                    focusedContainerColor = PaperBackground,
                    unfocusedContainerColor = PaperBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_riff_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SketchyButton(
                    onClick = onDismiss,
                    minHeight = 40.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = strings.cancelButton,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkBlack,
                        maxLines = 1
                    )
                }

                if (isUpdatingExisting) {
                    SketchyButton(
                        onClick = { onSave(titleText, true) },
                        minHeight = 40.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_riff_as_new_button")
                    ) {
                        Text(
                            text = strings.saveAsNewButton,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                            color = InkBlack,
                            maxLines = 1
                        )
                    }

                    SketchyButton(
                        onClick = { onSave(titleText, false) },
                        inverted = true,
                        minHeight = 40.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_riff_confirm_button")
                    ) {
                        Text(
                            text = strings.updateCurrentButton,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                            color = PaperSurface,
                            maxLines = 1
                        )
                    }
                } else {
                    SketchyButton(
                        onClick = { onSave(titleText, true) },
                        inverted = true,
                        minHeight = 40.dp,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("save_riff_confirm_button")
                    ) {
                        Text(
                            text = strings.saveButton,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = PaperSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SavedRiffsLibraryDialog(
    riffs: List<SavedRiffSummary>,
    activeRiffId: Long?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onLoadRiff: (Long) -> Unit,
    onDeleteRiff: (Long) -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PaperSurface)
                .sketchyBorder(doubleStroke = true)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = strings.savedRiffsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkBlack
                        )
                        Text(
                            text = strings.savedRiffsSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = InkMuted
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                        .background(PaperSurface)
                        .sketchyBorder(doubleStroke = false)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, strings.cancelButton, tint = InkBlack, modifier = Modifier.size(16.dp))
                }
            }

            if (riffs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PaperBackground)
                        .sketchyBorder(strokeColor = InkMuted, doubleStroke = false)
                        .padding(horizontal = 14.dp, vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.emptySavedRiffs,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = riffs, key = { it.id }) { riff ->
                        val isCurrent = riff.id == activeRiffId
                        val formattedTime = remember(riff.updatedAtMs) {
                            dateFormatter.format(Date(riff.updatedAtMs))
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) PlayheadHighlight.copy(alpha = 0.55f) else PaperBackground)
                                .sketchyBorder(
                                    strokeColor = if (isCurrent) InkBlack else InkMuted,
                                    doubleStroke = false
                                )
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = riff.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = InkBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .background(InkBlack)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = strings.activeBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                            color = PaperSurface
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "${riff.bpm} BPM • ${riff.tuning.displayName} • ${strings.headerSubtitle(riff.barsCount, formattedTime)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SketchyButton(
                                    onClick = { onLoadRiff(riff.id) },
                                    inverted = true,
                                    minHeight = 36.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("load_riff_button_${riff.id}")
                                ) {
                                    Text(
                                        text = strings.loadButton,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                        color = PaperSurface
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(36.dp)
                                        .background(PaperSurface)
                                        .sketchyBorder(strokeColor = AccentRust, doubleStroke = false)
                                        .clickable { onDeleteRiff(riff.id) }
                                        .testTag("delete_riff_button_${riff.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = strings.deleteRiffDesc,
                                        tint = AccentRust,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
