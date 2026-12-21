package com.timestampcamera.rebuild

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PREFS_NAME = "timestamp_camera_settings"
private const val PREF_FORMAT = "timestamp_format"
private const val PREF_SHOW_DATE = "show_date"
private const val PREF_SHOW_TIME = "show_time"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TimestampSettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun TimestampSettingsScreen() {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
    }
    var selectedFormat by remember {
        mutableStateOf(
            timestampCameraNormalizeTimestampFormat(
                preferences.getString(PREF_FORMAT, FIELD_PHOTO_DEFAULT_TIMESTAMP_FORMAT)
            )
        )
    }
    var showDate by remember { mutableStateOf(preferences.getBoolean(PREF_SHOW_DATE, true)) }
    var showTime by remember { mutableStateOf(preferences.getBoolean(PREF_SHOW_TIME, true)) }
    var formatDialogOpen by remember { mutableStateOf(false) }

    val currentTimestamp = remember {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
    }
    val preview = timestampCameraFormatTimestamp(
        value = currentTimestamp,
        formatId = selectedFormat,
        showDate = showDate,
        showTime = showTime
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Timestamp Camera",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text("إعدادات ختم التاريخ والوقت", style = MaterialTheme.typography.titleMedium)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("معاينة الختم", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = preview.ifBlank { "لا يوجد تاريخ أو وقت للعرض" },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                SettingSwitch("إظهار التاريخ", showDate) {
                    showDate = it
                    preferences.edit().putBoolean(PREF_SHOW_DATE, it).apply()
                }
                SettingSwitch("إظهار الوقت", showTime) {
                    showTime = it
                    preferences.edit().putBoolean(PREF_SHOW_TIME, it).apply()
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("تنسيق التاريخ والوقت", style = MaterialTheme.typography.titleSmall)
            Text(
                timestampCameraTimestampFormatLabel(selectedFormat),
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { formatDialogOpen = true }) {
                Text("اختيار التنسيق")
            }
            Text(
                text = "عدد التنسيقات المعتمدة: ${FIELD_PHOTO_TIMESTAMP_FORMATS.size}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            "هذه شاشة إعدادات أولية قابلة للاستخدام. واجهة الكاميرا ومطابقة بقية خيارات التطبيق ما زالت قيد التنفيذ.",
            style = MaterialTheme.typography.bodySmall
        )
    }

    if (formatDialogOpen) {
        AlertDialog(
            onDismissRequest = { formatDialogOpen = false },
            title = { Text("تنسيق التاريخ والوقت") },
            text = {
                LazyColumn {
                    items(FIELD_PHOTO_TIMESTAMP_FORMATS, key = { it.id }) { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    selectedFormat = option.id
                                    preferences.edit().putString(PREF_FORMAT, option.id).apply()
                                    formatDialogOpen = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedFormat == option.id,
                                onClick = {
                                    selectedFormat = option.id
                                    preferences.edit().putString(PREF_FORMAT, option.id).apply()
                                    formatDialogOpen = false
                                }
                            )
                            Text(option.label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { formatDialogOpen = false }) { Text("إغلاق") }
            }
        )
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
