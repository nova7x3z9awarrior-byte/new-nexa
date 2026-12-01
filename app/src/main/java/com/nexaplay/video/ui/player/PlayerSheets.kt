package com.nexaplay.video.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexaplay.video.data.model.AspectRatioMode
import com.nexaplay.video.data.model.BookmarkItem
import com.nexaplay.video.data.model.DecoderMode
import com.nexaplay.video.data.model.PlaybackQueueHolder
import com.nexaplay.video.data.model.PlayerDiagnostics
import com.nexaplay.video.data.model.VideoImageAdjustments
import com.nexaplay.video.data.prefs.PrefsRepository
import com.nexaplay.video.playback.NexaPlayerController
import com.nexaplay.video.playback.PlayerUiState
import com.nexaplay.video.ui.theme.NexaThemeTokens
import java.util.Locale

enum class ActivePlayerSheet {
    NONE,
    QUEUE,
    SPEED,
    AUDIO_EQ,
    SUBTITLES,
    DECODER,
    ASPECT_IMAGE,
    TOOLS,
    BOOKMARKS_CHAPTERS,
    SLEEP_TIMER,
    DIAGNOSTICS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    state: PlayerUiState,
    controller: NexaPlayerController,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val queue = PlaybackQueueHolder.queue.toList()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playing Queue (${queue.size})", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                Row {
                    IconButton(onClick = { controller.toggleShuffle() }) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (state.isShuffle) colors.primaryAccent else colors.secondaryText)
                    }
                    IconButton(onClick = { controller.cycleRepeatMode() }) {
                        Icon(Icons.Filled.Repeat, contentDescription = state.repeatMode.label, tint = if (state.repeatMode.code > 0) colors.primaryAccent else colors.secondaryText)
                    }
                }
            }
            HorizontalDivider(color = colors.borderDivider)
            Spacer(modifier = Modifier.height(6.dp))
            LazyColumn(modifier = Modifier.height(340.dp)) {
                itemsIndexed(queue) { idx, item ->
                    val current = idx == state.queueIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { controller.playQueueIndex(idx) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${idx + 1}.", color = if (current) colors.primaryAccent else colors.secondaryText, modifier = Modifier.width(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                color = if (current) colors.primaryAccent else colors.primaryText,
                                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(NexaPlayerController.formatMs(item.durationMs), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        IconButton(enabled = idx > 0, onClick = { controller.moveQueueItem(idx, idx - 1) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) colors.secondaryText else colors.disabledText, modifier = Modifier.size(16.dp))
                        }
                        IconButton(enabled = idx < queue.lastIndex, onClick = { controller.moveQueueItem(idx, idx + 1) }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = if (idx < queue.lastIndex) colors.secondaryText else colors.disabledText, modifier = Modifier.size(16.dp))
                        }
                        if (queue.size > 1) {
                            IconButton(onClick = { controller.removeFromQueue(idx) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = colors.errorDelete, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedBottomSheet(
    currentSpeed: Float,
    onSelectSpeed: (Float, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f, 4.0f)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Playback Speed", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                Text(String.format(Locale.US, "%.2fx", currentSpeed), style = MaterialTheme.typography.titleLarge, color = colors.primaryAccent)
            }
            Slider(
                value = currentSpeed,
                onValueChange = { onSelectSpeed((Math.round(it * 20f) / 20f).coerceIn(0.25f, 4.0f), false) },
                valueRange = 0.25f..4.0f,
                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { p ->
                    val active = kotlin.math.abs(currentSpeed - p) < 0.03f
                    OutlinedButton(
                        onClick = { onSelectSpeed(p, false) },
                        border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (active) colors.primaryAccent else Color.Transparent)
                    ) {
                        Text("${p}x", color = if (active) Color.White else colors.primaryText)
                    }
                }
            }
            TextButton(onClick = { onSelectSpeed(currentSpeed, true); onDismiss() }) {
                Text("Save ${String.format(Locale.US, "%.2fx", currentSpeed)} as Default Speed", color = colors.primaryAccent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioEqBottomSheet(
    state: PlayerUiState,
    controller: NexaPlayerController,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val presets = listOf("Off", "Flat", "Classical", "Club", "Dance", "Full Bass", "Pop", "Rock", "Soft")
    val freqs = listOf("60Hz", "170Hz", "310Hz", "600Hz", "1k", "3k", "6k", "12k", "14k", "16k")
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Audio Track & Equalizer", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            if (state.audioTracks.isEmpty()) {
                Text("No selectable audio tracks exposed yet.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            } else {
                state.audioTracks.forEach { tr ->
                    val active = tr.id == state.selectedAudioTrackId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { controller.selectAudioTrack(tr.id) }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr.name, color = if (active) colors.primaryAccent else colors.primaryText, style = MaterialTheme.typography.bodyLarge)
                        if (active) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(20.dp))
                    }
                }
            }
            HorizontalDivider(color = colors.borderDivider)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Volume Boost", color = colors.primaryText)
                Text("${state.volumeBoost}%", color = colors.primaryAccent)
            }
            Slider(
                value = state.volumeBoost.toFloat(),
                onValueChange = { controller.setVolumeBoost(it.toInt()) },
                valueRange = 50f..200f,
                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Audio Sync Delay: ${state.audioDelayMs} ms", color = colors.primaryText)
                Row {
                    TextButton(onClick = { controller.setAudioDelay(state.audioDelayMs - 100L) }) { Text("-100ms", color = colors.primaryAccent) }
                    TextButton(onClick = { controller.setAudioDelay(0L) }) { Text("0", color = colors.secondaryText) }
                    TextButton(onClick = { controller.setAudioDelay(state.audioDelayMs + 100L) }) { Text("+100ms", color = colors.primaryAccent) }
                }
            }
            HorizontalDivider(color = colors.borderDivider)
            Text("Equalizer Presets", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEachIndexed { idx, name ->
                    val active = state.eqPresetIndex == idx
                    OutlinedButton(
                        onClick = { controller.setEqualizerPreset(idx) },
                        border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (active) colors.primaryAccent else Color.Transparent)
                    ) {
                        Text(name, color = if (active) Color.White else colors.primaryText)
                    }
                }
            }
            Text("10-Band Custom Equalizer (-20dB to +20dB)", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
            freqs.forEachIndexed { idx, label ->
                val v = state.customEqBands.getOrElse(idx) { 0f }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, modifier = Modifier.width(42.dp))
                    Slider(
                        value = v,
                        onValueChange = { controller.setCustomEqualizerBand(idx, it) },
                        valueRange = -20f..20f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                    )
                    Text(String.format(Locale.US, "%+.0f", v), style = MaterialTheme.typography.labelSmall, color = colors.primaryText, modifier = Modifier.width(34.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleBottomSheet(
    state: PlayerUiState,
    controller: NexaPlayerController,
    onPickExternalSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Subtitles", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                OutlinedButton(onClick = { onDismiss(); onPickExternalSubtitle() }, border = BorderStroke(1.dp, colors.primaryAccent)) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Load File", color = colors.primaryAccent)
                }
            }
            if (state.subtitleTracks.isEmpty()) {
                Text("No subtitle tracks detected. Use 'Load File' to attach .srt, .ass, or .vtt.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            } else {
                state.subtitleTracks.forEach { tr ->
                    val active = tr.id == state.selectedSubtitleTrackId
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { controller.selectSubtitleTrack(tr.id) }.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr.name, color = if (active) colors.primaryAccent else colors.primaryText, style = MaterialTheme.typography.bodyLarge)
                        if (active) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(20.dp))
                    }
                }
            }
            HorizontalDivider(color = colors.borderDivider)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Subtitle Sync: ${state.subDelayMs} ms", color = colors.primaryText)
                Row {
                    TextButton(onClick = { controller.setSubtitleDelay(state.subDelayMs - 250L) }) { Text("-250ms", color = colors.primaryAccent) }
                    TextButton(onClick = { controller.setSubtitleDelay(0L) }) { Text("0", color = colors.secondaryText) }
                    TextButton(onClick = { controller.setSubtitleDelay(state.subDelayMs + 250L) }) { Text("+250ms", color = colors.primaryAccent) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DecoderSheet(
    state: PlayerUiState,
    controller: NexaPlayerController,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    var perVideoOnly by remember { mutableStateOf(true) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Switch Video Decoder", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Save for this video only", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                Switch(
                    checked = perVideoOnly,
                    onCheckedChange = { perVideoOnly = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primaryAccent)
                )
            }
            DecoderMode.entries.forEach { mode ->
                val active = state.decoderMode == mode
                Surface(
                    color = colors.cardBackground,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) colors.primaryAccent else colors.borderDivider),
                    modifier = Modifier.fillMaxWidth().clickable {
                        controller.switchDecoder(mode, perVideoOnly)
                        onDismiss()
                    }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.label, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                        }
                        if (active) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primaryAccent)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AspectAndImageSheet(
    state: PlayerUiState,
    controller: NexaPlayerController,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    var adj by remember(state.imageAdjustments) { mutableStateOf(state.imageAdjustments) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Aspect Ratio & Video Adjustments", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioMode.entries.forEach { m ->
                    val active = state.aspectRatio == m
                    OutlinedButton(
                        onClick = { controller.setAspectRatio(m) },
                        border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (active) colors.primaryAccent else Color.Transparent)
                    ) {
                        Text(m.label, color = if (active) Color.White else colors.primaryText)
                    }
                }
            }
            HorizontalDivider(color = colors.borderDivider)
            AdjSlider("Brightness", adj.brightness, 0.5f..1.8f) { adj = adj.copy(brightness = it) }
            AdjSlider("Contrast", adj.contrast, 0.5f..1.8f) { adj = adj.copy(contrast = it) }
            AdjSlider("Saturation", adj.saturation, 0.0f..2.0f) { adj = adj.copy(saturation = it) }
            AdjSlider("Gamma", adj.gamma, 0.5f..2.0f) { adj = adj.copy(gamma = it) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Deinterlace Filter", color = colors.primaryText)
                Switch(
                    checked = adj.deinterlace,
                    onCheckedChange = { adj = adj.copy(deinterlace = it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primaryAccent)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        adj = VideoImageAdjustments()
                        controller.updateImageAdjustments(adj, true)
                    },
                    border = BorderStroke(1.dp, colors.borderDivider),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset", color = colors.secondaryText)
                }
                Button(
                    onClick = {
                        controller.updateImageAdjustments(adj, true)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun AdjSlider(label: String, valFloat: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val colors = NexaThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText, modifier = Modifier.width(84.dp))
        Slider(
            value = valFloat,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
        )
        Text(String.format(Locale.US, "%.2f", valFloat), style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, modifier = Modifier.width(38.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerToolsSheet(
    state: PlayerUiState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleAbRepeat: () -> Unit,
    onFrameStep: () -> Unit,
    onToggleMirror: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAspectImage: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenDecoder: () -> Unit,
    onOpenPip: () -> Unit,
    onToggleBackgroundPlay: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Playback Tools", style = MaterialTheme.typography.titleLarge, color = colors.primaryText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
            ToolRow(Icons.Filled.Repeat, if (state.abPointB >= 0L) "A-B Loop Active (Tap to Clear)" else if (state.abPointA >= 0L) "Set A-B Point B" else "A-B Loop Repeat", colors.primaryAccent) { onDismiss(); onToggleAbRepeat() }
            ToolRow(Icons.Filled.SkipNext, "Frame Step (+1 Frame)", colors.primaryText) { onDismiss(); onFrameStep() }
            ToolRow(Icons.Filled.Bookmark, "Bookmarks & Chapters", colors.primaryText) { onDismiss(); onOpenBookmarks() }
            ToolRow(Icons.Filled.Flip, if (state.isMirrored) "Mirror Flip: ON" else "Mirror Flip Video", colors.primaryText) { onDismiss(); onToggleMirror() }
            ToolRow(Icons.Filled.Tune, "Aspect Ratio & Image Adjustments", colors.primaryText) { onDismiss(); onOpenAspectImage() }
            ToolRow(Icons.Filled.Memory, "Decoder Mode (${state.decoderMode.label})", colors.primaryText) { onDismiss(); onOpenDecoder() }
            ToolRow(Icons.Filled.Timer, "Sleep Timer (${state.sleepTimerMode})", colors.primaryText) { onDismiss(); onOpenSleepTimer() }
            ToolRow(Icons.Filled.PictureInPictureAlt, "Picture-in-Picture", colors.primaryText) { onDismiss(); onOpenPip() }
            ToolRow(Icons.Filled.Headphones, if (state.isBackgroundPlay) "Background Play: ON" else "Background Play: OFF", colors.primaryText) { onDismiss(); onToggleBackgroundPlay() }
            ToolRow(if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder, if (isFavorite) "Remove Favorite" else "Add to Favorites", if (isFavorite) colors.warning else colors.primaryText) { onDismiss(); onToggleFavorite() }
            ToolRow(Icons.AutoMirrored.Filled.PlaylistAdd, "Add to Playlist", colors.primaryText) { onDismiss(); onAddToPlaylist() }
            ToolRow(Icons.Filled.Info, "Playback & Stream Diagnostics", colors.primaryText) { onDismiss(); onOpenDiagnostics() }
            ToolRow(Icons.Filled.Settings, "Player Settings", colors.primaryText) { onDismiss(); onOpenSettings() }
        }
    }
}

@Composable
private fun ToolRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksChaptersSheet(
    state: PlayerUiState,
    prefs: PrefsRepository,
    controller: NexaPlayerController,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val videoKey = state.currentVideo?.stableKey ?: ""
    var bookmarks by remember(videoKey) { mutableStateOf(if (videoKey.isNotEmpty()) prefs.getBookmarks(videoKey) else emptyList<BookmarkItem>()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Bookmarks & Chapters", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                if (videoKey.isNotEmpty()) {
                    Button(
                        onClick = {
                            val pos = state.positionMs
                            prefs.addBookmark(videoKey, pos, "Bookmark ${NexaPlayerController.formatMs(pos)}")
                            bookmarks = prefs.getBookmarks(videoKey)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primaryAccent)
                    ) {
                        Text("Add @ ${NexaPlayerController.formatMs(state.positionMs)}", color = Color.White)
                    }
                }
            }
            if (state.chapters.isNotEmpty()) {
                Text("Embedded Chapters", style = MaterialTheme.typography.titleMedium, color = colors.primaryAccent)
                state.chapters.forEach { ch ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { controller.jumpToChapter(ch.index); onDismiss() }.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(ch.name, color = colors.primaryText, style = MaterialTheme.typography.bodyLarge)
                        Text(NexaPlayerController.formatMs(ch.timeOffsetMs), color = colors.secondaryText)
                    }
                }
                HorizontalDivider(color = colors.borderDivider)
            }
            Text("Saved Bookmarks", style = MaterialTheme.typography.titleMedium, color = colors.primaryAccent)
            if (bookmarks.isEmpty()) {
                Text("No bookmarks saved for this video.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
            } else {
                bookmarks.forEach { bm ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            controller.seekCoordinator.requestSeekImmediate(bm.positionMs, state.durationMs, true)
                            onDismiss()
                        }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bm.label, color = colors.primaryText, style = MaterialTheme.typography.bodyLarge)
                            Text(NexaPlayerController.formatMs(bm.positionMs), color = colors.primaryAccent, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = {
                            prefs.deleteBookmark(bm.id)
                            bookmarks = prefs.getBookmarks(videoKey)
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete bookmark", tint = colors.errorDelete)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    state: PlayerUiState,
    controller: NexaPlayerController,
    onDismiss: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sleep Timer (${state.sleepTimerMode})", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            listOf(15, 30, 45, 60, 90).forEach { mins ->
                Surface(
                    color = colors.cardBackground,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable { controller.setSleepMinutes(mins); onDismiss() }
                ) {
                    Text("$mins minutes", color = colors.primaryText, modifier = Modifier.padding(14.dp))
                }
            }
            Surface(color = colors.cardBackground, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { controller.setSleepAtEndOfVideo(); onDismiss() }) {
                Text("End of current video", color = colors.primaryText, modifier = Modifier.padding(14.dp))
            }
            Surface(color = colors.cardBackground, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth().clickable { controller.setSleepAtEndOfQueue(); onDismiss() }) {
                Text("End of queue", color = colors.primaryText, modifier = Modifier.padding(14.dp))
            }
            if (state.sleepTimerMode != "Off") {
                TextButton(onClick = { controller.cancelSleepTimer(); onDismiss() }) {
                    Text("Turn Off Sleep Timer", color = colors.errorDelete)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsSheet(diag: PlayerDiagnostics, onDismiss: () -> Unit) {
    val colors = NexaThemeTokens.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.secondaryBackground) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Playback Diagnostics", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
            HorizontalDivider(color = colors.borderDivider)
            DiagLine("File", diag.fileName)
            DiagLine("State", diag.playbackState)
            DiagLine("Container", diag.container)
            DiagLine("Video Codec", diag.videoCodec)
            DiagLine("Resolution", diag.resolution)
            DiagLine("Bit Depth", diag.bitDepth)
            DiagLine("Frame Rate", diag.frameRate)
            DiagLine("Bitrate", diag.bitrate)
            DiagLine("Audio Codec", diag.audioCodec)
            DiagLine("Audio Sample Rate", diag.audioSampleRate)
            DiagLine("Audio Channels", diag.audioChannels)
            DiagLine("Active Audio Track", diag.selectedAudioTrack)
            DiagLine("Active Subtitle", diag.selectedSubtitleTrack)
            DiagLine("Decoder Mode", diag.activeDecoderMode)
            DiagLine("Decoder Status", diag.hardwareStatus)
            DiagLine("Speed", "${diag.speed}x")
            DiagLine("Dropped Frames", diag.droppedFrames)
            if (diag.fallbackEvents.isNotEmpty()) {
                DiagLine("Fallback Log", diag.fallbackEvents.joinToString("\n"))
            }
            if (!diag.lastError.isNullOrBlank()) {
                DiagLine("Last Error", diag.lastError)
            }
        }
    }
}

@Composable
private fun DiagLine(label: String, value: String) {
    val colors = NexaThemeTokens.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.primaryText)
    }
}
