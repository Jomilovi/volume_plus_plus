package com.volume_plus_plus.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.volume_plus_plus.app.data.OverlayPrefs
import com.volume_plus_plus.app.i18n.strings

/** The percentage switch and the floating trigger's settings. */
@Composable
fun PercentAndTriggerSettings(prefs: OverlayPrefs, enabled: Boolean) {
    val s = strings()
    var percent by remember { mutableStateOf(prefs.isShowPercentEnabled()) }
    var trigger by remember { mutableStateOf(prefs.isTriggerEnabled()) }
    var size by remember { mutableStateOf(prefs.getTriggerSize()) }
    var opacity by remember { mutableStateOf(prefs.getTriggerOpacity()) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.showPercent, modifier = Modifier.weight(1f))
                Switch(
                    checked = percent,
                    enabled = enabled,
                    onCheckedChange = {
                        percent = it
                        prefs.setShowPercentEnabled(it)
                    },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.triggerTitle)
                    Text(
                        s.triggerDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = trigger,
                    onCheckedChange = {
                        trigger = it
                        prefs.setTriggerEnabled(it)
                    },
                )
            }
            if (trigger) {
                Text("${s.triggerSize}: ${(size * 100).toInt()}%")
                Slider(
                    value = size,
                    valueRange = 0.6f..2f,
                    onValueChange = { size = it },
                    onValueChangeFinished = { prefs.setTriggerLook(size, opacity) },
                )
                Text("${s.triggerOpacity}: ${(opacity * 100).toInt()}%")
                Slider(
                    value = opacity,
                    valueRange = 0.2f..1f,
                    onValueChange = { opacity = it },
                    onValueChangeFinished = { prefs.setTriggerLook(size, opacity) },
                )
            }
        }
    }
}
