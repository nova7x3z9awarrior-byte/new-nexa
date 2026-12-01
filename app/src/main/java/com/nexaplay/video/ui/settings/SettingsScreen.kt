package com.nexaplay.video.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.nexaplay.video.BuildConfig
import com.nexaplay.video.data.model.AspectRatioMode
import com.nexaplay.video.data.model.FolderSortField
import com.nexaplay.video.data.model.OrientationPref
import com.nexaplay.video.data.model.RepeatMode
import com.nexaplay.video.data.model.SearchScope
import com.nexaplay.video.data.model.VideoSortField
import com.nexaplay.video.data.prefs.PrefsRepository
import com.nexaplay.video.data.prefs.SettingsSnapshot
import com.nexaplay.video.data.vault.VaultManager
import com.nexaplay.video.ui.components.ColorPickerDialog
import com.nexaplay.video.ui.components.ConfirmationDialog
import com.nexaplay.video.ui.components.SortOptionsSheet
import com.nexaplay.video.ui.theme.NexaThemeTokens
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(
    prefs: PrefsRepository,
    settings: SettingsSnapshot,
    vaultManager: VaultManager,
    onBack: () -> Unit,
    onOpenThemeEditor: () -> Unit,
    onOpenDecoderCodecs: () -> Unit,
    onOpenVault: () -> Unit,
    onAddSafFolder: () -> Unit,
    onScanLibrary: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    var showCategoryManager by remember { mutableStateOf(false) }
    var showHiddenFolders by remember { mutableStateOf(false) }
    var showSafFolders by remember { mutableStateOf(false) }
    var showFolderSortSheet by remember { mutableStateOf(false) }
    var showDefaultVideoSortSheet by remember { mutableStateOf(false) }
    var showStartupPicker by remember { mutableStateOf(false) }
    var showSearchScopePicker by remember { mutableStateOf(false) }
    var showAspectPicker by remember { mutableStateOf(false) }
    var showOrientPicker by remember { mutableStateOf(false) }
    var showRepeatPicker by remember { mutableStateOf(false) }
    var showAudioLangPicker by remember { mutableStateOf(false) }
    var showSubLangPicker by remember { mutableStateOf(false) }
    var showSubEncodingPicker by remember { mutableStateOf(false) }
    var showSubColorPicker by remember { mutableStateOf(false) }
    var showSubBgColorPicker by remember { mutableStateOf(false) }
    var showResetGesturesConfirm by remember { mutableStateOf(false) }
    var showResetSubsConfirm by remember { mutableStateOf(false) }
    var showResetAudioConfirm by remember { mutableStateOf(false) }
    var showClearPositionsConfirm by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var showCrashLogDialog by remember { mutableStateOf(false) }

    fun matches(keywords: String): Boolean {
        val q = searchQuery.trim().lowercase()
        return q.isEmpty() || keywords.lowercase().contains(q)
    }

    fun toast(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        containerColor = colors.mainBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = colors.secondaryBackground) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("settings_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
                        }
                        Text("Settings", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Filter settings...", color = colors.secondaryText) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.secondaryText) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.secondaryText)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.primaryText,
                            unfocusedTextColor = colors.primaryText,
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.borderDivider,
                            focusedContainerColor = colors.cardBackground,
                            unfocusedContainerColor = colors.cardBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("settings_search_input")
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            // 1. Appearance & Themes
            if (matches("appearance theme dark light color corner grid density animation interface")) {
                item {
                    SettingsGroupCard("1. Appearance & Themes") {
                        SettingsClickRow(
                            title = "Theme Studio & Custom Colors",
                            subtitle = "${settings.builtInTheme.displayName} • ${settings.appearanceMode.label}",
                            onClick = onOpenThemeEditor
                        )
                    }
                }
            }

            // 2. Home Screen & Navigation
            if (matches("home screen navigation category order visibility resume startup view grid columns")) {
                item {
                    SettingsGroupCard("2. Home Screen & Navigation") {
                        SettingsClickRow(
                            title = "Category Order & Visibility",
                            subtitle = settings.categoryOrder.filter { it.visible }.joinToString(", ") { it.category.label },
                            onClick = { showCategoryManager = true }
                        )
                        SettingsDivider()
                        SettingsClickRow(
                            title = "Default Startup View",
                            valueText = when (settings.defaultStartupView) {
                                1 -> "All Videos"
                                2 -> "Last Category"
                                else -> "Folders"
                            },
                            onClick = { showStartupPicker = true }
                        )
                        SettingsDivider()
                        SettingsSwitchRow("Show Home Resume Button", "Quickly open the most recently played video", settings.showHomeResumeButton) {
                            prefs.setBool("show_home_resume", it) { s, v -> s.copy(showHomeResumeButton = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Show Folder Resume Bar", "Display last-played resume card inside each folder", settings.showFolderResumeBar) {
                            prefs.setBool("show_folder_resume", it) { s, v -> s.copy(showFolderResumeBar = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Remember Scroll & Filter State", "Preserve navigation state across screens", settings.rememberScrollAndFilter) {
                            prefs.setBool("remember_scroll", it) { s, v -> s.copy(rememberScrollAndFilter = v) }
                        }
                    }
                }
            }

            // 3. Library & Folders
            if (matches("library folders sort hidden extension badges scan saf clear per folder")) {
                item {
                    SettingsGroupCard("3. Library & Folders") {
                        SettingsClickRow(
                            title = "Default Folder Sort",
                            valueText = "${FolderSortField.entries.firstOrNull { it.name == settings.folderSort.field }?.label ?: "Name"} ${if (settings.folderSort.ascending) "↑" else "↓"}",
                            onClick = { showFolderSortSheet = true }
                        )
                        SettingsDivider()
                        SettingsClickRow(
                            title = "Default Video Sort",
                            subtitle = "Used for folders without a custom per-folder sort",
                            valueText = "${VideoSortField.entries.firstOrNull { it.name == settings.defaultVideoSort.field }?.label ?: "Name"} ${if (settings.defaultVideoSort.ascending) "↑" else "↓"}",
                            onClick = { showDefaultVideoSortSheet = true }
                        )
                        SettingsDivider()
                        SettingsClickRow(
                            title = "Reset Per-Folder Custom Sorts",
                            subtitle = "${settings.perFolderSort.size} folder(s) customized",
                            onClick = {
                                prefs.clearPerFolderSorts()
                                toast("Cleared per-folder sort overrides")
                            }
                        )
                        SettingsDivider()
                        SettingsClickRow(
                            title = "Hidden Folders Manager",
                            valueText = "${settings.excludedFolders.size}",
                            onClick = { showHiddenFolders = true }
                        )
                        SettingsDivider()
                        SettingsSwitchRow("Auto Scan on Launch", "Refresh MediaStore & SAF folders on app open", settings.autoScanOnLaunch) {
                            prefs.setBool("auto_scan", it) { s, v -> s.copy(autoScanOnLaunch = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Show File Extensions", "Display .mp4, .mkv, etc. on video titles", settings.showFileExtensions) {
                            prefs.setBool("show_ext", it) { s, v -> s.copy(showFileExtensions = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Show Hidden Files & Dot-Folders", "Include items starting with '.'", settings.showHiddenFiles) {
                            prefs.setBool("show_hidden", it) { s, v -> s.copy(showHiddenFiles = v) }
                            onScanLibrary()
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Show Quality & Subtitle Badges", "Display 4K, SUB, and Watched pills on thumbnails", settings.showVideoBadges) {
                            prefs.setBool("show_badges", it) { s, v -> s.copy(showVideoBadges = v) }
                        }
                    }
                }
            }

            // 4. Search
            if (matches("search scope metadata keyboard instant results")) {
                item {
                    SettingsGroupCard("4. Search") {
                        SettingsClickRow("Default Search Scope", valueText = settings.searchScope.label) {
                            showSearchScopePicker = true
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Include Metadata & Tags", "Match resolution labels (4K/1080p) and SUB tags", settings.searchIncludeMetadata) {
                            prefs.setBool("search_meta", it) { s, v -> s.copy(searchIncludeMetadata = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Auto-Open Keyboard", "Focus input and show keyboard when opening Search", settings.searchAutoKeyboard) {
                            prefs.setBool("search_kbd", it) { s, v -> s.copy(searchAutoKeyboard = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Instant Results While Typing", "Filter library live on every keystroke", settings.searchInstantResults) {
                            prefs.setBool("search_instant", it) { s, v -> s.copy(searchInstantResults = v) }
                        }
                    }
                }
            }

            // 5. Playback
            if (matches("playback speed seek resume auto play next aspect ratio orientation screen on repeat shuffle background pip")) {
                item {
                    SettingsGroupCard("5. Playback") {
                        SettingsSliderRow(
                            title = "Default Playback Speed",
                            valueLabel = String.format(Locale.US, "%.2fx", settings.defaultSpeed),
                            value = settings.defaultSpeed,
                            range = 0.25f..3.0f,
                            steps = 10
                        ) {
                            val snapped = (Math.round(it * 4f) / 4f).coerceIn(0.25f, 3.0f)
                            prefs.setFloat("def_speed", snapped) { s, v -> s.copy(defaultSpeed = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Remember Speed Per Video", "Restore speed independently per video", settings.rememberSpeedPerVideo) {
                            prefs.setBool("rem_speed_vid", it) { s, v -> s.copy(rememberSpeedPerVideo = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Reset Speed to 1.0x on Exit", "Restore normal 1.0x speed after closing player", settings.restoreNormalSpeedOnExit) {
                            prefs.setBool("restore_speed_exit", it) { s, v -> s.copy(restoreNormalSpeedOnExit = v) }
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Double-Tap Seek Interval",
                            valueLabel = "${settings.defaultSeekSec}s",
                            value = settings.defaultSeekSec.toFloat(),
                            range = 5f..60f,
                            steps = 10
                        ) {
                            val sec = (Math.round(it / 5f) * 5).coerceIn(5, 60)
                            prefs.setInt("seek_sec", sec) { s, v -> s.copy(defaultSeekSec = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Remember Playback Position", "Resume videos from last watched timestamp", settings.rememberPlaybackPosition) {
                            prefs.setBool("resume_play", it) { s, v -> s.copy(rememberPlaybackPosition = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Auto-Play Next Video", "Advance to next queue video when playback ends", settings.autoPlayNext) {
                            prefs.setBool("auto_next", it) { s, v -> s.copy(autoPlayNext = v) }
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Mark Watched Threshold",
                            valueLabel = "${settings.markCompletedPercent}%",
                            value = settings.markCompletedPercent.toFloat(),
                            range = 70f..100f,
                            steps = 5
                        ) {
                            prefs.setInt("complete_pct", it.toInt()) { s, v -> s.copy(markCompletedPercent = v) }
                        }
                        SettingsDivider()
                        SettingsClickRow("Default Aspect Ratio", valueText = settings.defaultAspectRatio.label) {
                            showAspectPicker = true
                        }
                        SettingsDivider()
                        SettingsClickRow("Default Orientation", valueText = settings.defaultOrientation.label) {
                            showOrientPicker = true
                        }
                        SettingsDivider()
                        SettingsClickRow("Default Repeat Mode", valueText = settings.defaultRepeatMode.label) {
                            showRepeatPicker = true
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Keep Screen On During Playback", "Prevent display sleep while playing", settings.keepScreenOn) {
                            prefs.setBool("keep_screen_on", it) { s, v -> s.copy(keepScreenOn = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Background Play by Default", "Keep playing audio when leaving player", settings.backgroundPlayDefault) {
                            prefs.setBool("bg_audio", it) { s, v -> s.copy(backgroundPlayDefault = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Auto Enter Picture-in-Picture", "Enter PiP when pressing Home during playback", settings.autoPipOnLeave) {
                            prefs.setBool("auto_pip", it) { s, v -> s.copy(autoPipOnLeave = v) }
                        }
                    }
                }
            }

            // 6. Fullscreen & System Bars
            if (matches("fullscreen system bars status bar nav clock hide controls tap pause remaining time")) {
                item {
                    SettingsGroupCard("6. Fullscreen & System Bars") {
                        SettingsSwitchRow("Start in Immersive Fullscreen", "Hide status & navigation bars on playback start", settings.immersiveStart) {
                            prefs.setBool("immersive_start", it) { s, v -> s.copy(immersiveStart = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Auto-Hide Controls", "Fade out player controls after inactivity", settings.autoHideControls) {
                            prefs.setBool("autohide_on", it) { s, v -> s.copy(autoHideControls = v) }
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Controls Auto-Hide Delay",
                            valueLabel = String.format(Locale.US, "%.1fs", settings.autoHideMs / 1000f),
                            value = settings.autoHideMs.toFloat(),
                            range = 1500f..8000f
                        ) {
                            prefs.setInt("autohide_ms", it.toInt()) { s, v -> s.copy(autoHideMs = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Tap to Show / Hide Controls", "Single tap toggles player overlay", settings.tapToShowControls) {
                            prefs.setBool("tap_show", it) { s, v -> s.copy(tapToShowControls = v, tapToHideControls = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Keep Controls Visible When Paused", "Show overlay automatically on pause", settings.showControlsWhenPaused) {
                            prefs.setBool("show_paused", it) { s, v -> s.copy(showControlsWhenPaused = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Hide Controls When Resumed", "Immediately return to fullscreen when resuming", settings.hideControlsWhenResumed) {
                            prefs.setBool("hide_resumed", it) { s, v -> s.copy(hideControlsWhenResumed = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Show Status Bar Clock in Overlay", "Reveal status bar when controls are visible", settings.showStatusBarClock) {
                            prefs.setBool("show_clock", it) { s, v -> s.copy(showStatusBarClock = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Show Navigation Bar With Controls", "Reveal system navigation bar alongside controls", settings.showNavBarWithControls) {
                            prefs.setBool("show_navbar", it) { s, v -> s.copy(showNavBarWithControls = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Show Remaining Time", "Display -MM:SS remaining instead of total duration", settings.showRemainingTime) {
                            prefs.setBool("show_rem_time", it) { s, v -> s.copy(showRemainingTime = v) }
                        }
                    }
                }
            }

            // 7. Gestures & Touch Controls
            if (matches("gestures touch swipe seek brightness volume sensitivity pinch zoom long press speed haptic hud")) {
                item {
                    SettingsGroupCard("7. Gestures & Touch Controls") {
                        SettingsSwitchRow("Single Tap Controls", "Toggle controls overlay on tap", settings.gestureTap) {
                            prefs.setBool("g_tap", it) { s, v -> s.copy(gestureTap = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Double-Tap Seek & Play/Pause", "Left/right double-tap seeks, center toggles play", settings.gestureDoubleTap) {
                            prefs.setBool("g_dbl", it) { s, v -> s.copy(gestureDoubleTap = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Horizontal Swipe Seek", "Drag horizontally across video to scrub timeline", settings.gestureSwipeSeek) {
                            prefs.setBool("g_seek", it) { s, v -> s.copy(gestureSwipeSeek = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Brightness Vertical Swipe", "Swipe vertically on ${if (settings.brightnessSide == 0) "left" else "right"} half", settings.gestureBrightness) {
                            prefs.setBool("g_bright", it) { s, v -> s.copy(gestureBrightness = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Volume Vertical Swipe", "Swipe vertically on ${if (settings.volumeSide == 1) "right" else "left"} half", settings.gestureVolume) {
                            prefs.setBool("g_vol", it) { s, v -> s.copy(gestureVolume = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Swap Volume & Brightness Sides", "Current: Brightness ${if (settings.brightnessSide == 0) "Left" else "Right"} / Volume ${if (settings.volumeSide == 1) "Right" else "Left"}", settings.brightnessSide == 1) { swap ->
                            val bSide = if (swap) 1 else 0
                            val vSide = if (swap) 0 else 1
                            prefs.setInt("bright_side", bSide) { s, v -> s.copy(brightnessSide = v) }
                            prefs.setInt("vol_side", vSide) { s, v -> s.copy(volumeSide = v) }
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Brightness Swipe Sensitivity",
                            valueLabel = String.format(Locale.US, "%.1fx", settings.brightnessSensitivity),
                            value = settings.brightnessSensitivity,
                            range = 0.5f..3.5f
                        ) {
                            prefs.setFloat("bright_sens", it) { s, v -> s.copy(brightnessSensitivity = v) }
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Volume Swipe Sensitivity",
                            valueLabel = String.format(Locale.US, "%.1fx", settings.volumeSensitivity),
                            value = settings.volumeSensitivity,
                            range = 0.5f..4.0f
                        ) {
                            prefs.setFloat("vol_sens", it) { s, v -> s.copy(volumeSensitivity = v) }
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Horizontal Seek Swipe Span",
                            valueLabel = "${settings.swipeSeekSpanSec}s",
                            value = settings.swipeSeekSpanSec.toFloat(),
                            range = 30f..300f
                        ) {
                            prefs.setInt("swipe_span_sec", it.toInt()) { s, v -> s.copy(swipeSeekSpanSec = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Pinch-to-Zoom", "Two-finger pinch to zoom video", settings.gesturePinchZoom) {
                            prefs.setBool("g_pinch", it) { s, v -> s.copy(gesturePinchZoom = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Long-Press Temporary Speed (${settings.longPressSpeedValue}x)", "Hold video for fast forward speed", settings.gestureLongPressSpeed) {
                            prefs.setBool("g_long", it) { s, v -> s.copy(gestureLongPressSpeed = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Compact Gesture HUD (Icon + % Only)", "Minimal compact brightness & volume pill", settings.compactGestureHud) {
                            prefs.setBool("compact_hud", it) { s, v -> s.copy(compactGestureHud = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Haptic Feedback", "Subtle tactile feedback on gestures & locks", settings.hapticFeedback) {
                            prefs.setBool("haptic_fb", it) { s, v -> s.copy(hapticFeedback = v) }
                        }
                        SettingsDivider()
                        SettingsClickRow("Reset Gesture Settings", destructive = true) { showResetGesturesConfirm = true }
                    }
                }
            }

            // 8. Audio & Equalizer
            if (matches("audio equalizer eq language fade focus mono downmix delay volume boost")) {
                item {
                    SettingsGroupCard("8. Audio & Equalizer") {
                        SettingsClickRow("Preferred Audio Language", valueText = settings.preferredAudioLanguage) {
                            showAudioLangPicker = true
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Smooth Audio Fade-In on Start", "Prevents startup clicks or pops when playback begins", settings.audioFadeInOnStart) {
                            prefs.setBool("audio_fade_in", it) { s, v -> s.copy(audioFadeInOnStart = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Respect Audio Focus", "Pause automatically when calls or other media take focus", settings.audioFocusEnabled) {
                            prefs.setBool("audio_focus", it) { s, v -> s.copy(audioFocusEnabled = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Mono Audio Downmix", "Combine stereo channels into mono", settings.stereoDownmixMono) {
                            prefs.setBool("mono_audio", it) { s, v -> s.copy(stereoDownmixMono = v) }
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Default Volume Boost",
                            valueLabel = "${settings.defaultVolumeBoost}%",
                            value = settings.defaultVolumeBoost.toFloat(),
                            range = 100f..200f
                        ) {
                            prefs.setInt("vol_boost", it.toInt()) { s, v -> s.copy(defaultVolumeBoost = v) }
                        }
                        SettingsDivider()
                        SettingsClickRow("Reset Audio Defaults", destructive = true) { showResetAudioConfirm = true }
                    }
                }
            }

            // 9. Subtitles
            if (matches("subtitles font size color background opacity outline shadow bold delay encoding language")) {
                item {
                    SettingsGroupCard("9. Subtitles") {
                        SettingsSwitchRow("Auto-Load Matching Subtitles", "Detect .srt/.ass/.vtt files beside video", settings.subAutoLoad) {
                            prefs.setBool("sub_auto", it) { s, v -> s.copy(subAutoLoad = v) }
                        }
                        SettingsDivider()
                        SettingsClickRow("Preferred Subtitle Language", valueText = settings.preferredSubLanguage) {
                            showSubLangPicker = true
                        }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Subtitle Font Size",
                            valueLabel = "${settings.subFontSize} pt",
                            value = settings.subFontSize.toFloat(),
                            range = 12f..42f
                        ) {
                            prefs.setInt("sub_size", it.toInt()) { s, v -> s.copy(subFontSize = v) }
                        }
                        SettingsDivider()
                        SettingsClickRow("Subtitle Text Color", valueText = settings.subFontColorHex) { showSubColorPicker = true }
                        SettingsDivider()
                        SettingsClickRow("Subtitle Background Color", valueText = settings.subBgColorHex) { showSubBgColorPicker = true }
                        SettingsDivider()
                        SettingsSliderRow(
                            title = "Background Opacity",
                            valueLabel = "${settings.subBgOpacity}%",
                            value = settings.subBgOpacity.toFloat(),
                            range = 0f..100f
                        ) {
                            prefs.setInt("sub_bg_op", it.toInt()) { s, v -> s.copy(subBgOpacity = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Outline Border", "Crisp text stroke for bright scenes", settings.subOutline) {
                            prefs.setBool("sub_outline", it) { s, v -> s.copy(subOutline = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Drop Shadow", "Subtle shadow behind subtitle glyphs", settings.subShadow) {
                            prefs.setBool("sub_shadow", it) { s, v -> s.copy(subShadow = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Bold Subtitle Text", "Render subtitles with bold weight", settings.subBold) {
                            prefs.setBool("sub_bold", it) { s, v -> s.copy(subBold = v) }
                        }
                        SettingsDivider()
                        SettingsClickRow("Text Encoding", valueText = settings.subEncoding) { showSubEncodingPicker = true }
                        SettingsDivider()
                        SettingsClickRow("Reset Subtitle Defaults", destructive = true) { showResetSubsConfirm = true }
                    }
                }
            }

            // 10. Decoder & Codecs
            if (matches("decoder codecs hardware software fallback 10bit hevc eac3 diagnostics")) {
                item {
                    SettingsGroupCard("10. Decoder & Codecs") {
                        SettingsClickRow(
                            title = "Decoder Mode & Live Codec Inspector",
                            subtitle = "Current: ${settings.defaultDecoderMode.label} • Auto Fallback ${if (settings.autoDecoderFallback) "ON" else "OFF"}",
                            onClick = onOpenDecoderCodecs
                        )
                    }
                }
            }

            // 11. Playlists & History
            if (matches("playlists duplicates history clear saved positions")) {
                item {
                    SettingsGroupCard("11. Playlists & History") {
                        SettingsSwitchRow("Save Playback History", "Record watched videos in Recently Played & Resume", settings.savePlaybackHistory) {
                            prefs.setBool("save_history", it) { s, v -> s.copy(savePlaybackHistory = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Allow Duplicate Playlist Entries", "Permit adding the same video more than once", settings.playlistAllowDuplicates) {
                            prefs.setBool("pl_allow_dup", it) { s, v -> s.copy(playlistAllowDuplicates = v) }
                        }
                        SettingsDivider()
                        SettingsClickRow("Clear Saved Playback Positions", destructive = true) { showClearPositionsConfirm = true }
                        SettingsDivider()
                        SettingsClickRow("Clear Playback History", destructive = true) { showClearHistoryConfirm = true }
                    }
                }
            }

            // 12. Private Vault & Security
            if (matches("private vault security pin biometric app lock kids lock confirm destructive")) {
                item {
                    SettingsGroupCard("12. Private Vault & Security") {
                        SettingsClickRow(
                            title = "Open Private Vault",
                            subtitle = if (vaultManager.hasPin()) "PIN configured • AES-256-GCM encryption active" else "Not yet configured",
                            onClick = onOpenVault
                        )
                        SettingsDivider()
                        SettingsSwitchRow("Biometric Unlock for Vault", "Allow fingerprint/face authentication", settings.vaultBiometricEnabled) {
                            prefs.setBool("vault_biometric", it) { s, v -> s.copy(vaultBiometricEnabled = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Auto-Lock Vault in Background", "Require PIN again when leaving vault/app", settings.vaultAutoLockOnBackground) {
                            prefs.setBool("vault_autolock", it) { s, v -> s.copy(vaultAutoLockOnBackground = v) }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("App Lock on Launch", "Require Vault PIN / Biometrics to open Nexa Player", settings.appLockEnabled) { enabled ->
                            if (enabled && !vaultManager.hasPin()) {
                                toast("Set a Private Vault PIN first before enabling App Lock")
                            } else {
                                prefs.setBool("app_lock", enabled) { s, v -> s.copy(appLockEnabled = v) }
                            }
                        }
                        SettingsDivider()
                        SettingsSwitchRow("Confirm Destructive Actions", "Ask confirmation before deleting files or resetting", settings.confirmDestructiveActions) {
                            prefs.setBool("confirm_destructive", it) { s, v -> s.copy(confirmDestructiveActions = v) }
                        }
                    }
                }
            }

            // 13. Notifications & Feedback
            if (matches("notifications background playback media controls feedback")) {
                item {
                    SettingsGroupCard("13. Notifications & Feedback") {
                        SettingsSwitchRow("Background Playback Notification", "Show persistent media controls during background play", settings.bgPlaybackNotification) {
                            prefs.setBool("bg_notif", it) { s, v -> s.copy(bgPlaybackNotification = v) }
                        }
                    }
                }
            }

            // 14. Storage & Permissions
            if (matches("storage permissions saf external folders rescan system settings")) {
                item {
                    SettingsGroupCard("14. Storage & Permissions") {
                        SettingsClickRow(
                            title = "External Folders (SAF)",
                            valueText = "${settings.safFolderUris.size}",
                            onClick = { showSafFolders = true }
                        )
                        SettingsDivider()
                        SettingsClickRow("Rescan Video Library Now") {
                            onScanLibrary()
                            toast("Library rescan started")
                        }
                        SettingsDivider()
                        SettingsClickRow("Open Android App Permissions") {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            context.startActivity(intent)
                        }
                    }
                }
            }

            // 15. About & Diagnostics
            if (matches("about version diagnostics crash log reset all settings offline")) {
                item {
                    SettingsGroupCard("15. About & Diagnostics") {
                        SettingsClickRow("Last Error / Crash Log", valueText = "View") { showCrashLogDialog = true }
                        SettingsDivider()
                        SettingsClickRow(
                            title = "Nexa Player v${BuildConfig.VERSION_NAME}",
                            subtitle = "100% Offline • LibVLC 3.5.1 + Jetpack Compose",
                            onClick = {}
                        )
                        SettingsDivider()
                        SettingsClickRow("Reset All App Settings", destructive = true) { showResetAllConfirm = true }
                    }
                }
            }
        }
    }

    // ---------- Supporting Dialogs ----------
    if (showCategoryManager) {
        CategoryManagerDialog(settings.categoryOrder, prefs) { showCategoryManager = false }
    }
    if (showHiddenFolders) {
        HiddenFoldersDialog(
            excluded = settings.excludedFolders,
            onUnhide = { prefs.unhideFolder(it); onScanLibrary() },
            onUnhideAll = { prefs.clearExcludedFolders(); onScanLibrary() },
            onDismiss = { showHiddenFolders = false }
        )
    }
    if (showSafFolders) {
        SafFoldersDialog(
            uris = settings.safFolderUris,
            onAddFolder = onAddSafFolder,
            onRemove = { prefs.removeSafFolderUri(it); onScanLibrary() },
            onDismiss = { showSafFolders = false }
        )
    }
    if (showFolderSortSheet) {
        SortOptionsSheet("Default Folder Sort", true, settings.folderSort, onApplyFolderSort = { f, a -> prefs.setFolderSort(f, a) }) {
            showFolderSortSheet = false
        }
    }
    if (showDefaultVideoSortSheet) {
        SortOptionsSheet("Default Video Sort", false, settings.defaultVideoSort, onApplyVideoSort = { f, a -> prefs.setDefaultVideoSort(f, a) }) {
            showDefaultVideoSortSheet = false
        }
    }
    if (showStartupPicker) {
        SingleChoiceDialog(
            title = "Default Startup View",
            options = listOf(0 to "Folders (Recommended)", 1 to "All Videos", 2 to "Last Selected Category"),
            selected = settings.defaultStartupView,
            onSelect = { prefs.setDefaultStartupView(it) },
            onDismiss = { showStartupPicker = false }
        )
    }
    if (showSearchScopePicker) {
        SingleChoiceDialog(
            title = "Default Search Scope",
            options = SearchScope.entries.map { it to it.label },
            selected = settings.searchScope,
            onSelect = { v -> prefs.setString("search_scope", v.name) { s, x -> s.copy(searchScope = SearchScope.valueOf(x)) } },
            onDismiss = { showSearchScopePicker = false }
        )
    }
    if (showAspectPicker) {
        SingleChoiceDialog(
            title = "Default Aspect Ratio",
            options = AspectRatioMode.entries.map { it to it.label },
            selected = settings.defaultAspectRatio,
            onSelect = { v -> prefs.setString("def_aspect", v.name) { s, x -> s.copy(defaultAspectRatio = AspectRatioMode.valueOf(x)) } },
            onDismiss = { showAspectPicker = false }
        )
    }
    if (showOrientPicker) {
        SingleChoiceDialog(
            title = "Default Orientation",
            options = OrientationPref.entries.map { it to it.label },
            selected = settings.defaultOrientation,
            onSelect = { v -> prefs.setInt("orient_mode", v.code) { s, x -> s.copy(defaultOrientation = OrientationPref.fromCode(x)) } },
            onDismiss = { showOrientPicker = false }
        )
    }
    if (showRepeatPicker) {
        SingleChoiceDialog(
            title = "Default Repeat Mode",
            options = RepeatMode.entries.map { it to it.label },
            selected = settings.defaultRepeatMode,
            onSelect = { v -> prefs.setInt("def_repeat", v.code) { s, x -> s.copy(defaultRepeatMode = RepeatMode.fromCode(x)) } },
            onDismiss = { showRepeatPicker = false }
        )
    }
    if (showAudioLangPicker) {
        val langs = listOf("Auto", "English", "Hindi", "Spanish", "French", "Japanese", "Korean", "Arabic")
        SingleChoiceDialog("Preferred Audio Language", langs.map { it to it }, settings.preferredAudioLanguage, {
            prefs.setString("audio_lang", it) { s, v -> s.copy(preferredAudioLanguage = v) }
        }) { showAudioLangPicker = false }
    }
    if (showSubLangPicker) {
        val langs = listOf("Auto", "English", "Hindi", "Spanish", "French", "Japanese", "Arabic")
        SingleChoiceDialog("Preferred Subtitle Language", langs.map { it to it }, settings.preferredSubLanguage, {
            prefs.setString("sub_lang", it) { s, v -> s.copy(preferredSubLanguage = v) }
        }) { showSubLangPicker = false }
    }
    if (showSubEncodingPicker) {
        val encs = listOf("UTF-8", "UTF-16", "ISO-8859-1", "Windows-1252", "Windows-1256")
        SingleChoiceDialog("Subtitle Character Encoding", encs.map { it to it }, settings.subEncoding, {
            prefs.setString("sub_enc", it) { s, v -> s.copy(subEncoding = v) }
        }) { showSubEncodingPicker = false }
    }
    if (showSubColorPicker) {
        ColorPickerDialog("Subtitle Text Color", settings.subFontColorHex, { hex ->
            prefs.setString("sub_fg", hex) { s, v -> s.copy(subFontColorHex = v) }
        }, null) { showSubColorPicker = false }
    }
    if (showSubBgColorPicker) {
        ColorPickerDialog("Subtitle Background Color", settings.subBgColorHex, { hex ->
            prefs.setString("sub_bg", hex) { s, v -> s.copy(subBgColorHex = v) }
        }, null) { showSubBgColorPicker = false }
    }
    if (showResetGesturesConfirm) {
        ConfirmationDialog("Reset Gesture Settings?", "Restore all gesture toggles and sensitivities to defaults?", "Reset", true, {
            prefs.resetGestureSettings()
            toast("Gesture settings reset")
        }) { showResetGesturesConfirm = false }
    }
    if (showResetAudioConfirm) {
        ConfirmationDialog("Reset Audio Defaults?", "Restore equalizer, volume boost, and audio options to defaults?", "Reset", true, {
            prefs.resetAudioSettings()
            toast("Audio settings reset")
        }) { showResetAudioConfirm = false }
    }
    if (showResetSubsConfirm) {
        ConfirmationDialog("Reset Subtitle Defaults?", "Restore subtitle size, colors, and encoding to defaults?", "Reset", true, {
            prefs.resetSubtitleSettings()
            toast("Subtitle settings reset")
        }) { showResetSubsConfirm = false }
    }
    if (showClearPositionsConfirm) {
        ConfirmationDialog("Clear Saved Positions?", "Reset all resume timestamps across your video library?", "Clear", true, {
            prefs.clearAllPositions()
            toast("Cleared all saved positions")
        }) { showClearPositionsConfirm = false }
    }
    if (showClearHistoryConfirm) {
        ConfirmationDialog("Clear Playback History?", "Clear Recently Played, Home Resume, and per-folder resume entries?", "Clear", true, {
            prefs.clearHistory()
            toast("Cleared playback history")
        }) { showClearHistoryConfirm = false }
    }
    if (showResetAllConfirm) {
        ConfirmationDialog("Reset All App Settings?", "Reset all themes, layout, playback, gesture, audio, subtitle, and security preferences? Playlists and favorites are kept.", "Reset All", true, {
            prefs.resetAllSettings()
            toast("All settings reset to defaults")
        }) { showResetAllConfirm = false }
    }
    if (showCrashLogDialog) {
        AlertDialog(
            onDismissRequest = { showCrashLogDialog = false },
            containerColor = colors.elevatedSurface,
            titleContentColor = colors.primaryText,
            title = { Text("Diagnostics & Crash Log", style = MaterialTheme.typography.titleLarge) },
            text = { Text(prefs.getLastCrashLog(), style = MaterialTheme.typography.bodySmall, color = colors.secondaryText) },
            confirmButton = {
                TextButton(onClick = { showCrashLogDialog = false }) { Text("Close", color = colors.primaryAccent) }
            }
        )
    }
}
