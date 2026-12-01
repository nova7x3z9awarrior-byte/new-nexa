package com.nexaplay.video.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nexaplay.video.data.prefs.AnimationPreference
import com.nexaplay.video.data.prefs.AppearanceMode
import com.nexaplay.video.data.prefs.BuiltInTheme
import com.nexaplay.video.data.prefs.CategoryIndicatorStyle
import com.nexaplay.video.data.prefs.DensityMode
import com.nexaplay.video.data.prefs.NavLabelMode
import com.nexaplay.video.data.prefs.PrefsRepository
import com.nexaplay.video.data.prefs.SelectedControlStyle
import com.nexaplay.video.data.prefs.SettingsSnapshot
import com.nexaplay.video.data.prefs.ThemeResolver
import com.nexaplay.video.data.prefs.ThumbnailSizeMode
import com.nexaplay.video.ui.components.ColorPickerDialog
import com.nexaplay.video.ui.theme.NexaThemeTokens

@Composable
fun ThemeEditorScreen(
    prefs: PrefsRepository,
    settings: SettingsSnapshot,
    onBack: () -> Unit
) {
    val colors = NexaThemeTokens.colors
    val custom = settings.customTheme
    val pt = settings.playerTheme
    val iface = settings.interfaceConfig

    var editingToken by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingTokenSetter by remember { mutableStateOf<((String?) -> Unit)?>(null) }

    fun openTokenPicker(label: String, current: Color, setter: (String?) -> Unit) {
        editingToken = label to ThemeResolver.toHex(current)
        editingTokenSetter = setter
    }

    Scaffold(
        containerColor = colors.mainBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = colors.secondaryBackground) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("theme_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.primaryText)
                    }
                    Text("Themes & Appearance", style = MaterialTheme.typography.titleLarge, color = colors.primaryText, modifier = Modifier.weight(1f))
                    TextButton(onClick = { prefs.resetAllAppearance() }, modifier = Modifier.testTag("theme_reset_all")) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset All", color = colors.primaryAccent)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            // 1. Live Preview Card
            item {
                val contrast = ThemeResolver.contrastRatio(colors.primaryText, colors.cardBackground)
                Surface(
                    color = colors.cardBackground,
                    shape = RoundedCornerShape(iface.cardCornerDp.dp),
                    border = BorderStroke(1.dp, colors.borderDivider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Live Theme Preview", style = MaterialTheme.typography.labelLarge, color = colors.secondaryText)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.primaryAccent)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Favorites", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primaryAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = colors.primaryAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Movies 4K HDR", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                Text("12 videos • 18.4 GB", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.playbackAccent)
                        }
                        // Mini player scrubber preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(colors.borderDivider)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.58f)
                                    .height(4.dp)
                                    .background(ThemeResolver.parseHexColor(pt.progressBarHex) ?: colors.playbackAccent)
                            )
                        }
                        if (contrast < 3.5f) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Low text contrast (${String.format("%.1f", contrast)}:1). Consider brighter text or darker cards.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.warning
                                )
                            }
                        }
                    }
                }
            }

            // 2. Global Appearance Mode
            item {
                SectionHeader("Global Appearance Mode")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppearanceMode.entries.forEach { mode ->
                        val active = settings.appearanceMode == mode
                        Surface(
                            color = if (active) colors.primaryAccent else colors.cardBackground,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("appearance_mode_${mode.name}")
                                .clickable { prefs.setAppearanceMode(mode) }
                        ) {
                            Text(
                                text = when (mode) {
                                    AppearanceMode.DARK -> "Dark"
                                    AppearanceMode.LIGHT -> "Light"
                                    AppearanceMode.FOLLOW_SYSTEM -> "System"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else colors.primaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // 3. Built-in Themes
            item {
                SectionHeader("Built-in Themes")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BuiltInTheme.entries.forEach { theme ->
                        val active = settings.builtInTheme == theme
                        val preview = ThemeResolver.basePaletteFor(theme, false, if (theme.isNaturallyLight) AppearanceMode.LIGHT else AppearanceMode.DARK)
                        Surface(
                            color = colors.cardBackground,
                            shape = RoundedCornerShape(iface.cardCornerDp.dp),
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) colors.primaryAccent else colors.borderDivider),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("theme_preset_${theme.id}")
                                .clickable { prefs.setBuiltInTheme(theme) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    SwatchDot(preview.mainBackground, colors.borderDivider)
                                    SwatchDot(preview.cardBackground, colors.borderDivider)
                                    SwatchDot(preview.primaryAccent, colors.borderDivider)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(theme.displayName, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                    Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                }
                                if (active) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Active theme", tint = colors.primaryAccent)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Advanced Custom Color Tokens (10 Tokens)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader("Custom Theme Colors")
                    TextButton(onClick = { prefs.resetCustomTheme() }) {
                        Text("Reset Colors", color = colors.primaryAccent)
                    }
                }
                val tokens = listOf(
                    Triple("Primary Accent", colors.primaryAccent) { v: String? -> prefs.setCustomTheme(custom.copy(primaryAccentHex = v)) },
                    Triple("Secondary Accent", colors.secondaryAccent) { v: String? -> prefs.setCustomTheme(custom.copy(secondaryAccentHex = v)) },
                    Triple("Main Background", colors.mainBackground) { v: String? -> prefs.setCustomTheme(custom.copy(mainBgHex = v)) },
                    Triple("Secondary Surface", colors.secondaryBackground) { v: String? -> prefs.setCustomTheme(custom.copy(secondaryBgHex = v)) },
                    Triple("Card Background", colors.cardBackground) { v: String? -> prefs.setCustomTheme(custom.copy(cardBgHex = v)) },
                    Triple("Primary Text", colors.primaryText) { v: String? -> prefs.setCustomTheme(custom.copy(primaryTextHex = v)) },
                    Triple("Secondary Text", colors.secondaryText) { v: String? -> prefs.setCustomTheme(custom.copy(secondaryTextHex = v)) },
                    Triple("Borders & Dividers", colors.borderDivider) { v: String? -> prefs.setCustomTheme(custom.copy(borderHex = v)) },
                    Triple("Playback Accent", colors.playbackAccent) { v: String? -> prefs.setCustomTheme(custom.copy(playbackAccentHex = v)) },
                    Triple("Selected Navigation", colors.selectedNavColor) { v: String? -> prefs.setCustomTheme(custom.copy(selectedNavHex = v)) }
                )
                Surface(
                    color = colors.cardBackground,
                    shape = RoundedCornerShape(iface.cardCornerDp.dp),
                    border = BorderStroke(1.dp, colors.borderDivider.copy(alpha = 0.55f))
                ) {
                    Column {
                        tokens.forEachIndexed { idx, (label, currentColor, setter) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openTokenPicker(label, currentColor, setter) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.primaryText, modifier = Modifier.weight(1f))
                                Text(ThemeResolver.toHex(currentColor), style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                                Spacer(modifier = Modifier.width(10.dp))
                                SwatchDot(currentColor, colors.borderDivider)
                            }
                            if (idx < tokens.lastIndex) HorizontalDivider(color = colors.borderDivider.copy(alpha = 0.4f))
                        }
                    }
                }
            }

            // 5. Playback Theme Customization
            item {
                SectionHeader("Playback Overlay Theme")
                Surface(
                    color = colors.cardBackground,
                    shape = RoundedCornerShape(iface.cardCornerDp.dp),
                    border = BorderStroke(1.dp, colors.borderDivider.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val c = ThemeResolver.parseHexColor(pt.progressBarHex) ?: colors.playbackAccent
                                    openTokenPicker("Seek Bar Color", c) { prefs.setPlayerTheme(pt.copy(progressBarHex = it)) }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Progress & Seek Bar Color", style = MaterialTheme.typography.bodyLarge, color = colors.primaryText, modifier = Modifier.weight(1f))
                            SwatchDot(ThemeResolver.parseHexColor(pt.progressBarHex) ?: colors.playbackAccent, colors.borderDivider)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val c = ThemeResolver.parseHexColor(pt.seekIndicatorHex) ?: colors.playbackAccent
                                    openTokenPicker("Seek Indicator Color", c) { prefs.setPlayerTheme(pt.copy(seekIndicatorHex = it)) }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Seek & HUD Highlight", style = MaterialTheme.typography.bodyLarge, color = colors.primaryText, modifier = Modifier.weight(1f))
                            SwatchDot(ThemeResolver.parseHexColor(pt.seekIndicatorHex) ?: colors.playbackAccent, colors.borderDivider)
                        }
                        Column {
                            Text("Control Panel Opacity: ${(pt.panelOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                            Slider(
                                value = pt.panelOpacity,
                                onValueChange = { prefs.setPlayerTheme(pt.copy(panelOpacity = it)) },
                                valueRange = 0.35f..0.95f,
                                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Compact Control Buttons", style = MaterialTheme.typography.bodyLarge, color = colors.primaryText)
                            Switch(
                                checked = pt.compactControls,
                                onCheckedChange = { prefs.setPlayerTheme(pt.copy(compactControls = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primaryAccent)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectedControlStyle.entries.forEach { st ->
                                val active = pt.selectedStyle == st
                                OutlinedButton(
                                    onClick = { prefs.setPlayerTheme(pt.copy(selectedStyle = st)) },
                                    border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (active) colors.primaryAccent.copy(alpha = 0.15f) else Color.Transparent
                                    )
                                ) {
                                    Text(st.label, color = if (active) colors.primaryAccent else colors.secondaryText)
                                }
                            }
                        }
                    }
                }
            }

            // 6. Interface Appearance Customization
            item {
                SectionHeader("Interface & Layout Appearance")
                Surface(
                    color = colors.cardBackground,
                    shape = RoundedCornerShape(iface.cardCornerDp.dp),
                    border = BorderStroke(1.dp, colors.borderDivider.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column {
                            Text("Card Corner Radius: ${iface.cardCornerDp} dp", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                            Slider(
                                value = iface.cardCornerDp.toFloat(),
                                onValueChange = { prefs.setInterfaceConfig(iface.copy(cardCornerDp = it.toInt())) },
                                valueRange = 4f..24f,
                                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                            )
                        }
                        Column {
                            Text("Grid Columns: ${iface.gridColumns}", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                            Slider(
                                value = iface.gridColumns.toFloat(),
                                onValueChange = { prefs.setInterfaceConfig(iface.copy(gridColumns = it.toInt())) },
                                valueRange = 2f..4f,
                                steps = 1,
                                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                            )
                        }
                        Text("Thumbnail Size", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThumbnailSizeMode.entries.forEach { m ->
                                val active = iface.thumbnailSize == m
                                OutlinedButton(
                                    onClick = { prefs.setInterfaceConfig(iface.copy(thumbnailSize = m)) },
                                    border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider)
                                ) {
                                    Text(m.label, color = if (active) colors.primaryAccent else colors.secondaryText)
                                }
                            }
                        }
                        Text("List Density", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DensityMode.entries.forEach { d ->
                                val active = iface.listDensity == d
                                OutlinedButton(
                                    onClick = { prefs.setInterfaceConfig(iface.copy(listDensity = d)) },
                                    border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider)
                                ) {
                                    Text(d.label, color = if (active) colors.primaryAccent else colors.secondaryText)
                                }
                            }
                        }
                        Text("Category Indicator Style", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryIndicatorStyle.entries.forEach { c ->
                                val active = iface.categoryIndicatorStyle == c
                                OutlinedButton(
                                    onClick = { prefs.setInterfaceConfig(iface.copy(categoryIndicatorStyle = c)) },
                                    border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider)
                                ) {
                                    Text(c.label, color = if (active) colors.primaryAccent else colors.secondaryText)
                                }
                            }
                        }
                        Text("Bottom Nav Labels", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NavLabelMode.entries.forEach { n ->
                                val active = iface.navLabelMode == n
                                OutlinedButton(
                                    onClick = { prefs.setInterfaceConfig(iface.copy(navLabelMode = n)) },
                                    border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider)
                                ) {
                                    Text(n.label, color = if (active) colors.primaryAccent else colors.secondaryText)
                                }
                            }
                        }
                        Text("Animations", style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnimationPreference.entries.forEach { a ->
                                val active = iface.animationPreference == a
                                OutlinedButton(
                                    onClick = { prefs.setInterfaceConfig(iface.copy(animationPreference = a)) },
                                    border = BorderStroke(1.dp, if (active) colors.primaryAccent else colors.borderDivider)
                                ) {
                                    Text(a.label, color = if (active) colors.primaryAccent else colors.secondaryText)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Metadata in Grid View", style = MaterialTheme.typography.bodyLarge, color = colors.primaryText)
                            Switch(
                                checked = iface.showGridMetadata,
                                onCheckedChange = { prefs.setInterfaceConfig(iface.copy(showGridMetadata = it)) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primaryAccent)
                            )
                        }
                    }
                }
            }
        }
    }

    editingToken?.let { (label, hex) ->
        ColorPickerDialog(
            title = label,
            initialHex = hex,
            onApply = { chosenHex -> editingTokenSetter?.invoke(chosenHex) },
            onResetToken = { editingTokenSetter?.invoke(null) },
            onDismiss = {
                editingToken = null
                editingTokenSetter = null
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = NexaThemeTokens.colors.primaryAccent,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun SwatchDot(color: Color, border: Color) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, border, CircleShape)
    )
}
