package com.volume_plus_plus.app.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import com.volume_plus_plus.app.data.BackdropEffect
import com.volume_plus_plus.app.data.OverlayCustomizationPrefs
import com.volume_plus_plus.app.data.OverlayPrefs
import com.volume_plus_plus.app.data.PanelImage
import com.volume_plus_plus.app.data.PanelSurface
import com.volume_plus_plus.app.data.VolumeLabelFormat
import com.volume_plus_plus.app.i18n.strings
import com.volume_plus_plus.app.overlay.AppVolumeController
import com.volume_plus_plus.app.overlay.EditOrientation
import com.volume_plus_plus.app.overlay.OverlayController
import com.volume_plus_plus.app.overlay.OverlayVersion
import com.volume_plus_plus.app.overlay.PanelComponent
import com.volume_plus_plus.app.overlay.PreviewConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private class LaunchableApp(val packageName: String, val label: String, val icon: ImageBitmap?)

private fun launchableApps(context: Context): List<LaunchableApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .distinctBy { it.activityInfo.packageName }
        .map {
            LaunchableApp(
                it.activityInfo.packageName,
                it.loadLabel(pm).toString(),
                runCatching { it.loadIcon(pm).toBitmap(96, 96).asImageBitmap() }.getOrNull(),
            )
        }
        .sortedBy { it.label.lowercase() }
}

/** Every surface setting of the panel, with the real panel previewed above them. */
@Composable
fun PanelSurfaceScreen(contentPadding: androidx.compose.foundation.layout.PaddingValues, onBack: () -> Unit) {
    val s = strings()
    val context = LocalContext.current
    val prefs = remember { OverlayPrefs(context) }

    var look by remember { mutableStateOf(prefs.getPanelSurface()) }
    var format by remember { mutableStateOf(prefs.getVolumeLabelFormat()) }
    var shortcuts by remember { mutableStateOf(prefs.getShortcutPackages()) }
    var hasImage by remember { mutableStateOf(PanelImage.exists(context)) }
    var imageStamp by remember { mutableIntStateOf(0) }
    var previewSheet by rememberSaveable { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }

    fun save(next: PanelSurface) {
        look = next
        prefs.setPanelSurface(next)
    }

    fun releaseImage(uri: String?) {
        if (uri == null) return
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    // ACTION_OPEN_DOCUMENT. A downscaled copy is what gets drawn, so the overlay never decodes
    // through a document provider while the panel is opening.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (PanelImage.save(context, uri)) {
            val previous = prefs.getBgImageUri()
            if (previous != uri.toString()) releaseImage(previous)
            prefs.setBgImageUri(uri.toString())
            hasImage = true
            imageStamp++
            save(look.copy(imageEnabled = true))
        } else {
            Toast.makeText(context, s.imageError, Toast.LENGTH_SHORT).show()
        }
    }

    // ── live preview ────────────────────────────────────────────────────────────────────────────
    val version = remember { OverlayVersion.current(prefs) }
    val host = remember { FrameLayout(context) }
    val config = remember {
        PreviewConfig(host).also {
            it.version = version
            it.customization = OverlayCustomizationPrefs(context).getFor(version)
        }
    }
    val volume = remember { AppVolumeController(context.applicationContext) }
    val controller = remember { OverlayController(context.applicationContext, volume, preview = config) }
    DisposableEffect(Unit) {
        onDispose {
            controller.destroy()
            volume.destroy()
        }
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(look, format, shortcuts, imageStamp, previewSheet, landscape) {
        config.orientation = if (landscape) EditOrientation.LANDSCAPE else EditOrientation.PORTRAIT
        config.component = if (previewSheet) PanelComponent.EXPANDED else PanelComponent.MAIN
        controller.showPreview()
    }

    Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← ${s.back}") }
            Text(s.surfaceTitle, style = MaterialTheme.typography.titleLarge)
        }

        Box(modifier = Modifier.fillMaxWidth().height(if (landscape) 180.dp else 360.dp).clipToBounds()) {
            // A colourful stand-in for the screen behind, so blur, dim and alpha can be judged.
            val blur = if (look.backdrop == BackdropEffect.BLUR) look.blurDp.dp else 0.dp
            Column(modifier = Modifier.fillMaxSize().blur(blur)) {
                listOf(Color(0xFF1565C0), Color(0xFFEF6C00), Color(0xFF2E7D32), Color(0xFF6A1B9A)).forEach {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f)
                            .background(Brush.horizontalGradient(listOf(it, Color.White))),
                    ) { Text("Aa 123 Volume++", modifier = Modifier.padding(12.dp), color = Color.Black) }
                }
            }
            if (look.backdrop == BackdropEffect.DIM) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = look.dimPct / 100f)))
            }
            AndroidView(factory = { host }, modifier = Modifier.fillMaxSize())
        }

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (version.hasExpanded) {
                Row {
                    Choice(s.previewMain, !previewSheet) { previewSheet = false }
                    Choice(s.previewSheet, previewSheet) { previewSheet = true }
                }
            }

            Section(s.surfaceShortcutsSection) {
                Text(shortcuts.size.toString() + " / " + OverlayPrefs.MAX_SHORTCUTS)
                TextButton(onClick = { choosing = true }) { Text(s.chooseApps) }
                Flag(s.mergeShortcuts, look.mergeShortcutBgs) { save(look.copy(mergeShortcutBgs = it)) }
                Level(s.shortcutCorner, look.shortcutCornerPct, 0..100, "%") {
                    save(look.copy(shortcutCornerPct = it))
                }
            }

            Section(s.surfaceShape) {
                Flag(s.lookSliderBg, look.sliderPanelBg) { save(look.copy(sliderPanelBg = it)) }
                Flag(s.lookCombine, look.mergeContiguousPanels) { save(look.copy(mergeContiguousPanels = it)) }
                Level(s.bgPadding, look.bgPaddingDp, 0..24, " dp") { save(look.copy(bgPaddingDp = it)) }
                val auto = look.panelCornerPct == PanelSurface.AUTO
                Level(
                    s.panelCorner, look.panelCornerPct.coerceAtLeast(0), 0..100, "%",
                    shown = if (auto) s.valueAuto else null,
                ) { save(look.copy(panelCornerPct = it)) }
                if (!auto) {
                    TextButton(onClick = { save(look.copy(panelCornerPct = PanelSurface.AUTO)) }) {
                        Text(s.valueAuto)
                    }
                }
            }

            Section(s.surfaceColorSection) {
                ColorSetting(s.surfaceColorName, look.surfaceColor) { save(look.copy(surfaceColor = it)) }
                Flag(s.lookGradient, look.gradientEnabled) { save(look.copy(gradientEnabled = it)) }
                if (look.gradientEnabled) {
                    ColorSetting(s.gradientStart, look.gradientStart) { save(look.copy(gradientStart = it)) }
                    ColorSetting(s.gradientEndName, look.gradientEnd) { save(look.copy(gradientEnd = it)) }
                    Level(s.gradientAngle, look.gradientAngle, 0..360, "°") { save(look.copy(gradientAngle = it)) }
                }
                Level(s.lookOpacity, look.alphaPct, 0..100, "%") { save(look.copy(alphaPct = it)) }
                Level(s.surfaceGlow, look.glowPct, 0..100, "%") { save(look.copy(glowPct = it)) }
            }

            Section(s.surfaceImageSection) {
                Flag(s.lookImage, look.imageEnabled) {
                    save(look.copy(imageEnabled = it))
                    if (it && !hasImage) picker.launch(arrayOf("image/*"))
                }
                Row {
                    TextButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text(s.lookPickImage) }
                    TextButton(
                        enabled = hasImage,
                        onClick = {
                            PanelImage.delete(context)
                            releaseImage(prefs.getBgImageUri())
                            prefs.setBgImageUri(null)
                            hasImage = false
                            imageStamp++
                            save(look.copy(imageEnabled = false))
                        },
                    ) { Text(s.imageDelete) }
                }
                if (look.imageEnabled) {
                    Level(s.imageScale, look.imageScalePct, 10..300, "%") { save(look.copy(imageScalePct = it)) }
                    Level(s.imageOffsetX, look.imageOffsetXPct, -100..100, "%") {
                        save(look.copy(imageOffsetXPct = it))
                    }
                    Level(s.imageOffsetY, look.imageOffsetYPct, -100..100, "%") {
                        save(look.copy(imageOffsetYPct = it))
                    }
                    Level(s.lookTint, look.imageTintPct, 0..100, "%") { save(look.copy(imageTintPct = it)) }
                }
            }

            Section(s.surfaceBackdropSection) {
                listOf(
                    BackdropEffect.NONE to s.backdropNone,
                    BackdropEffect.BLUR to s.backdropBlur,
                    BackdropEffect.DIM to s.backdropDim,
                ).forEach { (effect, label) ->
                    Choice(label, look.backdrop == effect) { save(look.copy(backdrop = effect)) }
                }
                if (look.backdrop == BackdropEffect.DIM) {
                    Level(s.backdropDimLevel, look.dimPct, 0..100, "%") { save(look.copy(dimPct = it)) }
                }
                if (look.backdrop == BackdropEffect.BLUR) {
                    Level(s.backdropBlurLevel, look.blurDp, 1..60, " dp") { save(look.copy(blurDp = it)) }
                }
            }

            Section(s.surfaceBorderSection) {
                Flag(s.borderEnabled, look.borderEnabled) { save(look.copy(borderEnabled = it)) }
                if (look.borderEnabled) {
                    Level(s.borderWidth, look.borderWidthDp, 1..6, " dp") { save(look.copy(borderWidthDp = it)) }
                    Level(s.borderGlow, look.borderGlowPct, 0..100, "%") { save(look.copy(borderGlowPct = it)) }
                }
            }

            Section(s.surfaceLabelsSection) {
                listOf(
                    VolumeLabelFormat.OFF to s.labelOff,
                    VolumeLabelFormat.FRACTION to s.labelFraction,
                    VolumeLabelFormat.PERCENT to s.labelPercent,
                ).forEach { (value, label) ->
                    Choice(label, format == value) {
                        format = value
                        prefs.setVolumeLabelFormat(value)
                    }
                }
            }
        }
    }

    if (choosing) {
        AppChooser(
            selected = shortcuts,
            onChange = {
                shortcuts = it
                prefs.setShortcutPackages(it)
            },
            onDismiss = { choosing = false },
        )
    }
}

@Composable
private fun AppChooser(selected: List<String>, onChange: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val s = strings()
    val context = LocalContext.current
    val apps by produceState(initialValue = emptyList<LaunchableApp>()) {
        value = withContext(Dispatchers.IO) { launchableApps(context) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${s.chooseApps} (${selected.size}/${OverlayPrefs.MAX_SHORTCUTS})") },
        text = {
            LazyColumn(modifier = Modifier.height(420.dp)) {
                items(apps, key = { it.packageName }) { app ->
                    val checked = app.packageName in selected
                    val enabled = checked || selected.size < OverlayPrefs.MAX_SHORTCUTS
                    val toggle = {
                        onChange(if (checked) selected - app.packageName else selected + app.packageName)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { toggle() },
                    ) {
                        app.icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(32.dp)) }
                        Text(app.label, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
                        Checkbox(checked = checked, enabled = enabled, onCheckedChange = { toggle() })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.done) } },
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun Flag(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Choice(title: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.selectable(selected = selected, onClick = onClick).padding(end = 12.dp),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(title)
    }
}

@Composable
private fun Level(
    title: String,
    value: Int,
    range: IntRange,
    unit: String,
    shown: String? = null,
    onChange: (Int) -> Unit,
) {
    Text("$title: ${shown ?: "$value$unit"}")
    Slider(
        value = value.toFloat(),
        valueRange = range.first.toFloat()..range.last.toFloat(),
        onValueChange = { if (it.toInt() != value) onChange(it.toInt()) },
    )
}

/** An ARGB colour edited by hex or channel; 0 means "keep the style's own colour". */
@Composable
private fun ColorSetting(title: String, color: Int, onChange: (Int) -> Unit) {
    val s = strings()
    var open by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 6.dp),
    ) {
        Text(title, modifier = Modifier.weight(1f))
        if (color == 0) {
            Text(s.valueAuto)
        } else {
            Box(
                modifier = Modifier.size(28.dp).background(Color(color), CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
        }
    }
    if (!open) return
    val current = if (color == 0) 0xFF202124.toInt() else color
    var hex by remember { mutableStateOf("%08X".format(current)) }

    fun set(next: Int) {
        hex = "%08X".format(next)
        onChange(next)
    }

    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(40.dp).background(Color(current)))
                OutlinedTextField(
                    value = hex,
                    onValueChange = { typed ->
                        hex = typed.filter { it.isDigit() || it.uppercaseChar() in 'A'..'F' }.take(8)
                        if (hex.length == 8) onChange(hex.toLong(16).toInt())
                    },
                    label = { Text("AARRGGBB") },
                    singleLine = true,
                )
                listOf("A" to 24, "R" to 16, "G" to 8, "B" to 0).forEach { (name, shift) ->
                    Level(name, (current ushr shift) and 0xFF, 0..255, "") {
                        set((current and (0xFF shl shift).inv()) or (it shl shift))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(s.done) } },
        dismissButton = {
            TextButton(
                onClick = {
                    onChange(0)
                    open = false
                },
            ) { Text(s.valueAuto) }
        },
    )
}
