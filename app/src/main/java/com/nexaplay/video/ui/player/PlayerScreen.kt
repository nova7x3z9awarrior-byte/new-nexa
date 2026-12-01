package com.nexaplay.video.ui.player

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nexaplay.video.data.prefs.PrefsRepository
import com.nexaplay.video.data.prefs.SettingsSnapshot
import com.nexaplay.video.data.prefs.ThemeResolver
import com.nexaplay.video.playback.NexaPlayerController
import com.nexaplay.video.playback.PlayerUiState
import com.nexaplay.video.ui.components.PlaylistPickerDialog
import com.nexaplay.video.ui.theme.NexaThemeTokens
import kotlinx.coroutines.delay
import org.videolan.libvlc.util.VLCVideoLayout
import java.util.Locale
import kotlin.math.abs

private enum class GestureAxis { NONE, BRIGHTNESS, VOLUME, SEEK }

@Composable
fun PlayerScreen(
    controller: NexaPlayerController,
    state: PlayerUiState,
    settings: SettingsSnapshot,
    prefs: PrefsRepository,
    isInPip: Boolean,
    brightnessPercent: Int,
    volumePercent: Int,
    onAdjustBrightness: (Float) -> Int,
    onAdjustVolume: (Float) -> Int,
    onControlsVisibilityChanged: (Boolean) -> Unit,
    onToggleOrientation: () -> Unit,
    onTakeScreenshot: (VLCVideoLayout?) -> Unit,
    onPickExternalSubtitle: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val playerTheme = NexaThemeTokens.playerTheme
    val view = LocalView.current
    val density = LocalDensity.current

    val accent = ThemeResolver.parseHexColor(playerTheme.progressBarHex) ?: colors.playbackAccent
    val seekColor = ThemeResolver.parseHexColor(playerTheme.seekIndicatorHex) ?: accent
    val iconColor = ThemeResolver.parseHexColor(playerTheme.buttonIconHex) ?: Color.White
    val panelAlpha = playerTheme.panelOpacity

    var videoLayoutRef by remember { mutableStateOf<VLCVideoLayout?>(null) }
    var surfaceSize by remember { mutableStateOf(IntSize(1, 1)) }
    var controlsVisible by remember { mutableStateOf(settings.showControlsOnStart) }
    var isLocked by remember { mutableStateOf(false) }
    var isKidsLock by remember { mutableStateOf(settings.kidsLockDefault) }
    var unlockButtonVisible by remember { mutableStateOf(false) }
    var showRemaining by remember(settings.showRemainingTime) { mutableStateOf(settings.showRemainingTime) }
    var activeSheet by remember { mutableStateOf(ActivePlayerSheet.NONE) }
    var showPlaylistPicker by remember { mutableStateOf(false) }

    // Compact Gesture HUD states (Brightness / Volume ONLY Icon + Percentage; Seek HUD)
    var compactBrightnessText by remember { mutableStateOf<String?>(null) }
    var compactVolumeText by remember { mutableStateOf<String?>(null) }
    var seekHudText by remember { mutableStateOf<Pair<String, String>?>(null) }
    var doubleTapHudText by remember { mutableStateOf<String?>(null) }
    var tempSpeedActive by remember { mutableStateOf(false) }
    var hudClearNonce by remember { mutableIntStateOf(0) }

    // Scrubbing state
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubMs by remember { mutableLongStateOf(0L) }

    // Sync system bars whenever overlay visibility changes
    LaunchedEffect(controlsVisible, isInPip, isLocked) {
        onControlsVisibilityChanged(controlsVisible && !isInPip && !isLocked)
    }

    // Pause/Resume auto visibility rules
    LaunchedEffect(state.isPlaying) {
        if (!state.isPlaying && settings.showControlsWhenPaused && !isLocked && !isInPip) {
            controlsVisible = true
        } else if (state.isPlaying && settings.hideControlsWhenResumed && !isScrubbing) {
            controlsVisible = false
        }
    }

    // Auto-hide timer for controls
    LaunchedEffect(controlsVisible, state.isPlaying, isScrubbing, activeSheet) {
        if (controlsVisible && state.isPlaying && settings.autoHideControls && !isScrubbing && activeSheet == ActivePlayerSheet.NONE) {
            delay(settings.autoHideMs.toLong())
            controlsVisible = false
        }
    }

    // Auto-hide gesture HUDs
    LaunchedEffect(hudClearNonce) {
        if (hudClearNonce > 0) {
            delay(950L)
            compactBrightnessText = null
            compactVolumeText = null
            seekHudText = null
            doubleTapHudText = null
        }
    }

    // Auto-hide unlock pill
    LaunchedEffect(unlockButtonVisible, isLocked) {
        if (unlockButtonVisible && isLocked) {
            delay(2800L)
            unlockButtonVisible = false
        }
    }

    // Auto-dismiss transient status banner
    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2200L)
            controller.clearBanners()
        }
    }

    val touchSlopPx = with(density) { settings.gestureThresholdDp.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { surfaceSize = it }
    ) {
        // LibVLC Video Surface
        AndroidView(
            factory = { ctx ->
                VLCVideoLayout(ctx).also { layout ->
                    videoLayoutRef = layout
                    controller.attachVideoLayout(layout)
                }
            },
            update = { layout ->
                videoLayoutRef = layout
                controller.attachVideoLayout(layout)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture Detection Layer (disabled when in PiP)
        if (!isInPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked, isKidsLock, settings) {
                        detectTapGestures(
                            onTap = {
                                if (isLocked || isKidsLock) {
                                    unlockButtonVisible = !unlockButtonVisible
                                } else if (settings.gestureTap) {
                                    controlsVisible = if (controlsVisible && settings.tapToHideControls) false
                                    else if (!controlsVisible && settings.tapToShowControls) true
                                    else controlsVisible
                                }
                            },
                            onDoubleTap = { offset ->
                                if (isLocked || isKidsLock || !settings.gestureDoubleTap) return@detectTapGestures
                                val w = surfaceSize.width.toFloat().coerceAtLeast(1f)
                                val xFrac = offset.x / w
                                val deltaMs = settings.defaultSeekSec * 1000L
                                when {
                                    xFrac < 0.34f -> {
                                        controller.seekRelative(-deltaMs)
                                        doubleTapHudText = "-${settings.defaultSeekSec}s"
                                        hudClearNonce++
                                    }
                                    xFrac > 0.66f -> {
                                        controller.seekRelative(deltaMs)
                                        doubleTapHudText = "+${settings.defaultSeekSec}s"
                                        hudClearNonce++
                                    }
                                    else -> {
                                        controller.togglePlayPause()
                                        doubleTapHudText = if (state.isPlaying) "Paused" else "Playing"
                                        hudClearNonce++
                                    }
                                }
                                if (settings.hapticFeedback) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            },
                            onLongPress = {
                                if (!isLocked && !isKidsLock && settings.gestureLongPressSpeed) {
                                    tempSpeedActive = true
                                    controller.setTemporarySpeed(settings.longPressSpeedValue)
                                    if (settings.hapticFeedback) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                }
                            },
                            onPress = {
                                tryAwaitRelease()
                                if (tempSpeedActive) {
                                    tempSpeedActive = false
                                    controller.setTemporarySpeed(null)
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked, isKidsLock, settings, surfaceSize) {
                        var axis = GestureAxis.NONE
                        var totalDx = 0f
                        var totalDy = 0f
                        var seekBaseMs = 0L
                        var lastSeekTargetMs = 0L
                        detectDragGestures(
                            onDragStart = {
                                axis = GestureAxis.NONE
                                totalDx = 0f
                                totalDy = 0f
                                seekBaseMs = controller.seekCoordinator.currentBasePosition(state.positionMs)
                                lastSeekTargetMs = seekBaseMs
                            },
                            onDragEnd = {
                                if (axis == GestureAxis.SEEK && state.durationMs > 0L) {
                                    controller.seekCoordinator.requestSeekImmediate(lastSeekTargetMs, state.durationMs, fast = true)
                                }
                                axis = GestureAxis.NONE
                                hudClearNonce++
                            },
                            onDragCancel = {
                                axis = GestureAxis.NONE
                                hudClearNonce++
                            },
                            onDrag = { change, dragAmount ->
                                if (isLocked || isKidsLock) return@detectDragGestures
                                change.consume()
                                totalDx += dragAmount.x
                                totalDy += dragAmount.y

                                val h = surfaceSize.height.toFloat().coerceAtLeast(1f)
                                val w = surfaceSize.width.toFloat().coerceAtLeast(1f)

                                if (axis == GestureAxis.NONE) {
                                    if (abs(totalDx) > touchSlopPx && abs(totalDx) > abs(totalDy) * 1.2f) {
                                        if (settings.gestureSwipeSeek) axis = GestureAxis.SEEK
                                    } else if (abs(totalDy) > touchSlopPx && abs(totalDy) > abs(totalDx) * 1.2f) {
                                        val isLeft = change.position.x < w / 2f
                                        val targetIsBright = (isLeft && settings.brightnessSide == 0) || (!isLeft && settings.brightnessSide == 1)
                                        axis = when {
                                            targetIsBright && settings.gestureBrightness -> GestureAxis.BRIGHTNESS
                                            !targetIsBright && settings.gestureVolume -> GestureAxis.VOLUME
                                            else -> GestureAxis.NONE
                                        }
                                    }
                                }

                                when (axis) {
                                    GestureAxis.BRIGHTNESS -> {
                                        val deltaNorm = (-dragAmount.y / h) * settings.brightnessSensitivity
                                        val pct = onAdjustBrightness(deltaNorm)
                                        compactVolumeText = null
                                        compactBrightnessText = "$pct%"
                                        hudClearNonce++
                                    }
                                    GestureAxis.VOLUME -> {
                                        val deltaNorm = (-dragAmount.y / h) * settings.volumeSensitivity
                                        val pct = onAdjustVolume(deltaNorm)
                                        compactBrightnessText = null
                                        compactVolumeText = "$pct%"
                                        hudClearNonce++
                                    }
                                    GestureAxis.SEEK -> {
                                        val dur = state.durationMs
                                        if (dur > 0L) {
                                            val deltaMs = ((totalDx / w) * settings.swipeSeekSpanSec * 1000f).toLong()
                                            val target = (seekBaseMs + deltaMs).coerceIn(0L, dur)
                                            lastSeekTargetMs = target
                                            controller.seekScrubTo(target)
                                            val diffSec = (target - seekBaseMs) / 1000L
                                            val sign = if (diffSec >= 0) "+" else ""
                                            seekHudText = NexaPlayerController.formatMs(target) to "${sign}${diffSec}s"
                                            hudClearNonce++
                                        }
                                    }
                                    GestureAxis.NONE -> {}
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked, isKidsLock, settings.gesturePinchZoom) {
                        if (!settings.gesturePinchZoom) return@pointerInput
                        detectTransformGestures { _, _, zoom, _ ->
                            if (!isLocked && !isKidsLock && abs(zoom - 1f) > 0.015f) {
                                controller.setZoomScale(state.zoomScale * zoom)
                            }
                        }
                    }
            )
        }

        // Buffering / Vault Decryption Indicator
        if (state.isBuffering || state.isPreparingVault) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = accent, modifier = Modifier.size(44.dp))
                if (state.isPreparingVault) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Decrypting Private Video...", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Compact Brightness HUD (Icon + Percentage ONLY, independent of control overlay)
        AnimatedVisibility(
            visible = compactBrightnessText != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp)
                .testTag("compact_brightness_hud")
        ) {
            CompactIconPercentHud(
                icon = Icons.Filled.BrightnessHigh,
                percentText = compactBrightnessText ?: "$brightnessPercent%",
                accentColor = seekColor
            )
        }

        // Compact Volume HUD (Icon + Percentage ONLY, independent of control overlay)
        AnimatedVisibility(
            visible = compactVolumeText != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 42.dp)
                .testTag("compact_volume_hud")
        ) {
            val pctNum = compactVolumeText?.removeSuffix("%")?.toIntOrNull() ?: volumePercent
            CompactIconPercentHud(
                icon = if (pctNum == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                percentText = compactVolumeText ?: "$volumePercent%",
                accentColor = seekColor
            )
        }

        // Horizontal Swipe Seek HUD
        AnimatedVisibility(
            visible = seekHudText != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            seekHudText?.let { (target, delta) ->
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, seekColor.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(target, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(delta, style = MaterialTheme.typography.labelLarge, color = seekColor)
                    }
                }
            }
        }

        // Double-Tap & Temp Speed Badges
        AnimatedVisibility(
            visible = doubleTapHudText != null && !isInPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(color = Color.Black.copy(alpha = 0.7f), shape = RoundedCornerShape(24.dp)) {
                Text(
                    text = doubleTapHudText ?: "",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        if (tempSpeedActive && !isInPip) {
            Surface(
                color = Color.Black.copy(alpha = 0.75f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
            ) {
                Text(
                    text = "${settings.longPressSpeedValue}x Speed >>",
                    color = accent,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Transient Status / Error Banner
        val banner = state.errorBanner ?: state.statusBanner
        if (banner != null && !isInPip) {
            Surface(
                color = if (state.errorBanner != null) colors.errorDelete.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.75f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (controlsVisible) 130.dp else 36.dp, start = 20.dp, end = 20.dp)
            ) {
                Text(
                    text = banner,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Locked / Kids Lock Unlock Floating Pill
        if ((isLocked || isKidsLock) && unlockButtonVisible && !isInPip) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, accent),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp)
                    .clickable {
                        isLocked = false
                        isKidsLock = false
                        unlockButtonVisible = false
                        controlsVisible = true
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.LockOpen, contentDescription = "Unlock player", tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isKidsLock) "Exit Kids Lock" else "Unlock Screen", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Main Player Control Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isInPip && !isLocked && !isKidsLock,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Scrim + Top Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = panelAlpha), Color.Transparent)
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("player_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = iconColor)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.currentVideo?.displayTitle(settings.showFileExtensions) ?: "Nexa Player",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.queueSize > 1) {
                                Text(
                                    text = "Queue ${state.queueIndex + 1} / ${state.queueSize}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }
                        // Quick Decoder Pill
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .testTag("player_decoder_pill")
                                .clickable { activeSheet = ActivePlayerSheet.DECODER }
                        ) {
                            Text(
                                text = when (state.decoderMode) {
                                    com.nexaplay.video.data.model.DecoderMode.HARDWARE -> "HW"
                                    com.nexaplay.video.data.model.DecoderMode.HARDWARE_PLUS -> "HW+"
                                    com.nexaplay.video.data.model.DecoderMode.SOFTWARE -> "SW"
                                    com.nexaplay.video.data.model.DecoderMode.AUTO -> "AUTO"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(onClick = { activeSheet = ActivePlayerSheet.QUEUE }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue", tint = iconColor)
                        }
                        IconButton(onClick = { onTakeScreenshot(videoLayoutRef) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "Screenshot", tint = iconColor)
                        }
                        IconButton(onClick = { controller.setMuted(!state.isMuted) }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Mute",
                                tint = if (state.isMuted) accent else iconColor
                            )
                        }
                        IconButton(onClick = onToggleOrientation, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Filled.ScreenRotation, contentDescription = "Rotate screen", tint = iconColor)
                        }
                    }
                }

                // Center Play/Pause + Seek Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { controller.playPrevious() },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f))
                    ) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = iconColor, modifier = Modifier.size(28.dp))
                    }
                    IconButton(
                        onClick = { controller.seekRelative(-(settings.defaultSeekSec * 1000L)) },
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f))
                    ) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Seek back", tint = iconColor, modifier = Modifier.size(30.dp))
                    }
                    IconButton(
                        onClick = { controller.togglePlayPause() },
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.92f))
                            .testTag("player_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    IconButton(
                        onClick = { controller.seekRelative(settings.defaultSeekSec * 1000L) },
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f))
                    ) {
                        Icon(Icons.Filled.Forward10, contentDescription = "Seek forward", tint = iconColor, modifier = Modifier.size(30.dp))
                    }
                    IconButton(
                        onClick = { controller.playNext() },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.48f))
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = iconColor, modifier = Modifier.size(28.dp))
                    }
                }

                // Bottom Scrim + Scrubber + Quick Tool Row
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = panelAlpha))
                            )
                        )
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    val dispPos = if (isScrubbing) scrubMs else state.positionMs
                    val dur = state.durationMs.coerceAtLeast(1L)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = NexaPlayerController.formatMs(dispPos),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Slider(
                            value = dispPos.toFloat().coerceIn(0f, dur.toFloat()),
                            onValueChange = {
                                isScrubbing = true
                                scrubMs = it.toLong()
                                controller.seekScrubTo(scrubMs)
                            },
                            onValueChangeFinished = {
                                controller.seekCoordinator.requestSeekImmediate(scrubMs, dur, fast = true)
                                isScrubbing = false
                            },
                            valueRange = 0f..dur.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("player_scrubber")
                        )
                        Text(
                            text = if (showRemaining) "-${NexaPlayerController.formatMs((dur - dispPos).coerceAtLeast(0L))}" else NexaPlayerController.formatMs(dur),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.clickable { showRemaining = !showRemaining }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(if (playerTheme.compactControls) 6.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomToolChip(Icons.Filled.Lock, "Lock", iconColor) {
                            isLocked = true
                            controlsVisible = false
                            unlockButtonVisible = true
                        }
                        BottomToolChip(Icons.Filled.ChildCare, "Kids", iconColor) {
                            isKidsLock = true
                            controlsVisible = false
                            unlockButtonVisible = true
                        }
                        BottomToolChip(Icons.Filled.Speed, "${state.speed}x", if (state.speed != 1.0f) accent else iconColor) {
                            activeSheet = ActivePlayerSheet.SPEED
                        }
                        BottomToolChip(Icons.Filled.GraphicEq, "Audio/EQ", iconColor) {
                            activeSheet = ActivePlayerSheet.AUDIO_EQ
                        }
                        BottomToolChip(Icons.Filled.Subtitles, "Subtitles", if (state.selectedSubtitleTrackId >= 0) accent else iconColor) {
                            activeSheet = ActivePlayerSheet.SUBTITLES
                        }
                        BottomToolChip(Icons.Filled.AspectRatio, state.aspectRatio.label, iconColor) {
                            controller.cycleAspectRatio()
                        }
                        BottomToolChip(Icons.Filled.Headphones, "Bg Play", if (state.isBackgroundPlay) accent else iconColor) {
                            controller.toggleBackgroundPlay()
                        }
                        BottomToolChip(Icons.Filled.PictureInPictureAlt, "PiP", iconColor) {
                            onEnterPip()
                        }
                        BottomToolChip(Icons.Filled.MoreHoriz, "More", iconColor) {
                            activeSheet = ActivePlayerSheet.TOOLS
                        }
                    }
                }
            }
        }
    }

    // ---------- Active Bottom Sheets ----------
    when (activeSheet) {
        ActivePlayerSheet.QUEUE -> QueueBottomSheet(state, controller) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.SPEED -> SpeedBottomSheet(state.speed, { spd, persist -> controller.setSpeed(spd, persist) }) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.AUDIO_EQ -> AudioEqBottomSheet(state, controller) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.SUBTITLES -> SubtitleBottomSheet(state, controller, onPickExternalSubtitle) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.DECODER -> DecoderSheet(state, controller) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.ASPECT_IMAGE -> AspectAndImageSheet(state, controller) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.BOOKMARKS_CHAPTERS -> BookmarksChaptersSheet(state, prefs, controller) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.SLEEP_TIMER -> SleepTimerSheet(state, controller) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.DIAGNOSTICS -> DiagnosticsSheet(state.diagnostics) { activeSheet = ActivePlayerSheet.NONE }
        ActivePlayerSheet.TOOLS -> PlayerToolsSheet(
            state = state,
            isFavorite = state.currentVideo?.let { prefs.isFavorite(it.stableKey) } ?: false,
            onToggleFavorite = { state.currentVideo?.let { prefs.toggleFavorite(it.stableKey) } },
            onAddToPlaylist = { showPlaylistPicker = true },
            onToggleAbRepeat = controller::toggleAbPoint,
            onFrameStep = controller::stepFrameForward,
            onToggleMirror = controller::toggleMirror,
            onOpenSleepTimer = { activeSheet = ActivePlayerSheet.SLEEP_TIMER },
            onOpenBookmarks = { activeSheet = ActivePlayerSheet.BOOKMARKS_CHAPTERS },
            onOpenAspectImage = { activeSheet = ActivePlayerSheet.ASPECT_IMAGE },
            onOpenDiagnostics = { activeSheet = ActivePlayerSheet.DIAGNOSTICS },
            onOpenDecoder = { activeSheet = ActivePlayerSheet.DECODER },
            onOpenPip = onEnterPip,
            onToggleBackgroundPlay = controller::toggleBackgroundPlay,
            onOpenSettings = onOpenSettings,
            onDismiss = { activeSheet = ActivePlayerSheet.NONE }
        )
        ActivePlayerSheet.NONE -> {}
    }

    if (showPlaylistPicker && state.currentVideo != null) {
        PlaylistPickerDialog(
            playlists = prefs.getPlaylists(),
            onSelectPlaylist = { pl -> prefs.addToPlaylist(pl.id, listOf(state.currentVideo.stableKey)) },
            onCreatePlaylist = { name -> prefs.createPlaylist(name, listOf(state.currentVideo.stableKey)) },
            onDismiss = { showPlaylistPicker = false }
        )
    }
}

@Composable
private fun CompactIconPercentHud(
    icon: ImageVector,
    percentText: String,
    accentColor: Color
) {
    Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
            Text(
                text = percentText,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun BottomToolChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}
