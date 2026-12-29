package com.volume_plus_plus.app.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.volume_plus_plus.app.data.ThemeStore
import com.volume_plus_plus.app.i18n.strings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

/** Save, apply, delete, export and import themes. */
@Composable
fun ThemeSettings(enabled: Boolean) {
    val s = strings()
    val context = LocalContext.current
    val store = remember(context) { ThemeStore(context) }
    var names by remember { mutableStateOf(store.names()) }
    var name by remember { mutableStateOf("") }
    var exporting by rememberSaveable { mutableStateOf("") }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val text = store.export(exporting)
        if (uri != null && text != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray()) }
            }.isSuccess
            toast(if (ok) s.themeDone else s.themeError)
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val imported = runCatching {
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    // Read a bounded amount: a theme is only a few kilobytes.
                    val chars = CharArray(200_001)
                    val reader = input.reader()
                    var total = 0
                    while (total < chars.size) {
                        val read = reader.read(chars, total, chars.size - total)
                        if (read < 0) break
                        total += read
                    }
                    String(chars, 0, total)
                }
            }.getOrNull()?.let(store::import)
            names = store.names()
            toast(if (imported != null) s.themeDone else s.themeError)
        }
    }

    SettingsCard {
        Text(s.themeTitle, style = MaterialTheme.typography.bodyLarge)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(40) },
            label = { Text(s.themeName) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    store.save(name.trim())
                    names = store.names()
                    name = ""
                },
            ) { Text(s.themeSave) }
            TextButton(onClick = { importer.launch(arrayOf("*/*")) }) { Text(s.themeImport) }
        }
        names.forEach { theme ->
            Text(theme)
            Row {
                TextButton(
                    enabled = enabled,
                    onClick = {
                        if (store.apply(theme)) (context as? Activity)?.recreate() else toast(s.themeError)
                    },
                ) { Text(s.themeApply) }
                TextButton(
                    onClick = {
                        exporting = theme
                        val date = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
                        val safe = theme.replace(Regex("[^\\p{L}\\p{N}]+"), "-")
                        exporter.launch("Tema-${safe}_${date}_.json")
                    },
                ) { Text(s.themeExport) }
                TextButton(
                    onClick = {
                        store.delete(theme)
                        names = store.names()
                    },
                ) { Text(s.themeDelete) }
            }
        }
    }
}
