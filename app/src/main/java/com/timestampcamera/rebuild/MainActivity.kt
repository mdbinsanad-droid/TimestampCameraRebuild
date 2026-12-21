package com.timestampcamera.rebuild

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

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
                    var showSettings by remember { mutableStateOf(false) }
                    if (showSettings) {
                        TimestampSettingsScreen(onBack = { showSettings = false })
                    } else {
                        CameraHomeScreen(onOpenSettings = { showSettings = true })
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraHomeScreen(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (!granted) cameraError = "يلزم السماح باستخدام الكاميرا لعرض المعاينة والتصوير."
    }

    DisposableEffect(cameraExecutor) {
        onDispose { cameraExecutor.shutdown() }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Timestamp Camera", style = MaterialTheme.typography.titleLarge)
            Button(onClick = onOpenSettings) { Text("الإعدادات") }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (hasCameraPermission) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        PreviewView(viewContext).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            val providerFuture = ProcessCameraProvider.getInstance(viewContext)
                            providerFuture.addListener({
                                try {
                                    val provider = providerFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = surfaceProvider
                                    }
                                    val capture = ImageCapture.Builder()
                                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                        .build()
                                    provider.unbindAll()
                                    provider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        capture
                                    )
                                    imageCapture = capture
                                    cameraError = null
                                } catch (error: Exception) {
                                    cameraError = error.localizedMessage ?: "تعذر تشغيل الكاميرا."
                                }
                            }, ContextCompat.getMainExecutor(viewContext))
                        }
                    }
                )
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(cameraError ?: "إذن الكاميرا مطلوب.")
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("السماح بالكاميرا")
                    }
                }
            }
            if (cameraError != null && hasCameraPermission) {
                Text(cameraError.orEmpty(), modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                modifier = Modifier.size(width = 160.dp, height = 52.dp),
                enabled = hasCameraPermission && imageCapture != null,
                onClick = {
                    val capture = imageCapture ?: return@Button
                    val name = "IMG_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.jpg")
                        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/TimestampCamera")
                        }
                    }
                    val output = ImageCapture.OutputFileOptions.Builder(
                        context.contentResolver,
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        values
                    ).build()
                    capture.takePicture(
                        output,
                        cameraExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                                ContextCompat.getMainExecutor(context).execute {
                                    Toast.makeText(context, "تم حفظ الصورة", Toast.LENGTH_SHORT).show()
                                }
                            }
                            override fun onError(exception: ImageCaptureException) {
                                ContextCompat.getMainExecutor(context).execute {
                                    Toast.makeText(context, "فشل التصوير: ${exception.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    )
                }
            ) { Text("التقاط صورة") }
        }
    }
}

@Composable
private fun TimestampSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
    }
    var selectedFormat by remember {
        mutableStateOf(timestampCameraNormalizeTimestampFormat(
            preferences.getString(PREF_FORMAT, FIELD_PHOTO_DEFAULT_TIMESTAMP_FORMAT)
        ))
    }
    var showDate by remember { mutableStateOf(preferences.getBoolean(PREF_SHOW_DATE, true)) }
    var showTime by remember { mutableStateOf(preferences.getBoolean(PREF_SHOW_TIME, true)) }
    var formatDialogOpen by remember { mutableStateOf(false) }

    val currentTimestamp = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()) }
    val preview = timestampCameraFormatTimestamp(currentTimestamp, selectedFormat, showDate, showTime)

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("إعدادات ختم التاريخ والوقت", style = MaterialTheme.typography.titleLarge)
            Button(onClick = onBack) { Text("رجوع") }
        }
        Surface(modifier = Modifier.fillMaxWidth(), tonalElevation = 2.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("معاينة الختم", style = MaterialTheme.typography.titleSmall)
                Text(preview.ifBlank { "لا يوجد تاريخ أو وقت للعرض" }, style = MaterialTheme.typography.titleMedium)
            }
        }
        Surface(modifier = Modifier.fillMaxWidth(), tonalElevation = 1.dp) {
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
            Text(timestampCameraTimestampFormatLabel(selectedFormat))
            Button(onClick = { formatDialogOpen = true }) { Text("اختيار التنسيق") }
            Text("عدد التنسيقات المعتمدة: ${FIELD_PHOTO_TIMESTAMP_FORMATS.size}")
        }
    }

    if (formatDialogOpen) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { formatDialogOpen = false },
            title = { Text("تنسيق التاريخ والوقت") },
            text = {
                androidx.compose.foundation.lazy.LazyColumn {
                    items(FIELD_PHOTO_TIMESTAMP_FORMATS, key = { it.id }) { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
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
                androidx.compose.material3.TextButton(onClick = { formatDialogOpen = false }) { Text("إغلاق") }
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
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
