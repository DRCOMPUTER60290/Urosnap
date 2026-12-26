package com.example.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.ImageSanitizer
import com.example.ai.ScannedMeasurementRow
import com.example.data.ScanDocumentType
import com.example.ui.components.ErrorBanner
import com.example.ui.components.SmallTag
import com.example.ui.theme.UrosnapTheme

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel,
    aiConsentGranted: Boolean,
    onGrantConsent: () -> Unit,
    onOpenManualEntry: () -> Unit,
    onSavedSuccess: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.analyzeUri(context, uri, tempFileToDelete = null)
        }
    }

    val ext = UrosnapTheme.extended

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(stringResource(R.string.scanner_title), style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Analyse assistée par Google Gemini · Photo supprimée automatiquement après lecture",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!aiConsentGranted) {
                item {
                    ConsentCard(
                        onAccept = onGrantConsent,
                        onManual = onOpenManualEntry
                    )
                }
                return@LazyColumn
            }

            when (val state = uiState) {
                is ScannerUiState.Analyzing -> {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ext.cardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(stringResource(R.string.scanner_analyzing), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Suppression des métadonnées EXIF, transcription structurée et vérification des incertitudes…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is ScannerUiState.Error -> {
                    item {
                        ErrorBanner(
                            message = state.message,
                            onRetry = { viewModel.reset() }
                        )
                    }
                    if (state.photoDeleted) {
                        item { PhotoDeletedChip() }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.reset() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Nouveau scan")
                            }
                            OutlinedButton(
                                onClick = onOpenManualEntry,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Saisie manuelle")
                            }
                        }
                    }
                }

                is ScannerUiState.Review -> {
                    item { PhotoDeletedChip() }
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${stringResource(R.string.scanner_review_title)} — ${state.result.detectedDocumentType}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${state.result.rows.size} ligne(s) détectée(s) · Lisibilité : ${state.result.readabilityStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (!state.result.generalWarning.isNullOrBlank()) {
                                    Text(
                                        text = "⚠ ${state.result.generalWarning}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.warning
                                    )
                                }
                            }
                        }
                    }

                    items(state.result.rows, key = { it.rowId }) { row ->
                        ReviewRowCard(
                            row = row,
                            onChange = { updated -> viewModel.updateRow(row.rowId) { updated } }
                        )
                    }

                    if (state.result.isGraduatedContainer) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = ext.warningContainer,
                                border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = state.graduatedConfirmed,
                                        onCheckedChange = { viewModel.setGraduatedConfirmed(it) },
                                        modifier = Modifier.testTag("scanner_graduated_checkbox")
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.scanner_graduated_confirm),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ext.warning
                                        )
                                        Text(
                                            text = stringResource(R.string.scanner_graduated_warning),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        val selectedCount = state.result.rows.count { it.selected }
                        val canSave = selectedCount > 0 && (!state.result.isGraduatedContainer || state.graduatedConfirmed)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.reset() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text(stringResource(R.string.action_cancel)) }
                            Button(
                                onClick = { viewModel.saveSelectedRows(onSavedSuccess) },
                                enabled = canSave,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 48.dp)
                                    .testTag("scanner_save_selected_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Valider ($selectedCount)")
                            }
                        }
                    }
                }

                is ScannerUiState.Saved -> {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = ext.successContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ext.success, modifier = Modifier.size(44.dp))
                                Text("${state.count} mesure(s) enregistrée(s)", style = MaterialTheme.typography.headlineSmall)
                                Text("La photo temporaire a été définitivement supprimée.", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { viewModel.reset() }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text("Scanner un autre document")
                                }
                            }
                        }
                    }
                }

                ScannerUiState.Ready -> {
                    item {
                        Text("Type de support à analyser", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ScanDocumentType.entries) { type ->
                                FilterChip(
                                    selected = selectedType == type,
                                    onClick = { viewModel.selectDocumentType(type) },
                                    label = { Text(type.labelFr) },
                                    modifier = Modifier.testTag("scan_type_${type.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedType.hintFr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    item {
                        if (hasCameraPermission) {
                            CameraXCapturePanel(
                                onCaptureSuccess = { file ->
                                    viewModel.analyzeUri(context, Uri.fromFile(file), tempFileToDelete = file)
                                },
                                onCaptureError = { msg ->
                                    Log.e("ScannerScreen", msg)
                                }
                            )
                        } else {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, ext.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                    }
                                    Text("Appareil photo", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "Autorisez la caméra pour photographier directement vos fiches, écrans de bladder scanner ou récipients gradués.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("scanner_grant_camera_button")
                                    ) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Activer la caméra")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("scanner_gallery_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.scanner_pick_gallery), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenManualEntry,
                                modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Manuel")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsentCard(
    onAccept: () -> Unit,
    onManual: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UrosnapTheme.extended.cardBorder),
        modifier = Modifier.fillMaxWidth().testTag("scanner_consent_card")
    ) {
        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Text(stringResource(R.string.scanner_consent_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(R.string.scanner_consent_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAccept,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("scanner_consent_accept")
            ) { Text(stringResource(R.string.scanner_consent_accept)) }
            OutlinedButton(
                onClick = onManual,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("scanner_consent_decline")
            ) { Text(stringResource(R.string.scanner_consent_decline)) }
        }
    }
}

@Composable
private fun CameraXCapturePanel(
    onCaptureSuccess: (java.io.File) -> Unit,
    onCaptureError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                onCaptureError("Erreur CameraX : ${e.localizedMessage}")
            }
        }
        future.addListener(listener, ContextCompat.getMainExecutor(context))
        onDispose {
            runCatching { future.get().unbindAll() }
        }
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Black),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
        ) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
            // Subtle framing overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Transparent)
            )
            Button(
                onClick = {
                    val tempFile = ImageSanitizer.createTempCaptureFile(context)
                    val opts = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                    imageCapture.takePicture(
                        opts,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                onCaptureSuccess(tempFile)
                            }
                            override fun onError(exception: ImageCaptureException) {
                                ImageSanitizer.deleteTempFileSafely(tempFile)
                                onCaptureError(exception.localizedMessage ?: "Échec de la capture photo")
                            }
                        }
                    )
                },
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .heightIn(min = 52.dp)
                    .testTag("scanner_capture_button")
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = stringResource(R.string.scanner_take_photo))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.scanner_take_photo))
            }
        }
    }
}

@Composable
private fun PhotoDeletedChip() {
    val ext = UrosnapTheme.extended
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.successContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = ext.success, modifier = Modifier.size(18.dp))
            Text(
                stringResource(R.string.scanner_photo_deleted),
                style = MaterialTheme.typography.labelMedium,
                color = ext.success
            )
        }
    }
}

@Composable
private fun ReviewRowCard(
    row: ScannedMeasurementRow,
    onChange: (ScannedMeasurementRow) -> Unit
) {
    val ext = UrosnapTheme.extended
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (row.hasAnyUncertainty()) 1.5.dp else 1.dp,
            color = if (row.hasAnyUncertainty()) ext.warning else ext.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = row.selected,
                        onCheckedChange = { onChange(row.copy(selected = it)) }
                    )
                    Column {
                        Text(
                            text = if (row.measurementType.isNotBlank()) row.measurementType.replace("_", " ").replaceFirstChar { it.uppercase() } else "Mesure détectée",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text("${row.dateText} · ${row.timeText}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (row.hasAnyUncertainty()) {
                    SmallTag(
                        text = stringResource(R.string.scanner_uncertain_badge),
                        color = ext.warning,
                        bg = ext.warningContainer
                    )
                }
            }

            if (row.hasAnyUncertainty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ext.warning, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Champs incertains : ${row.uncertainFields.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.warning
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = row.dateText,
                    onValueChange = { onChange(row.copy(dateText = it)) },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = row.timeText,
                    onValueChange = { onChange(row.copy(timeText = it)) },
                    label = { Text("Heure") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReviewIntField("Uriné (mL)", row.voidedVolumeMl, Modifier.weight(1f)) {
                    onChange(row.copy(voidedVolumeMl = it, uncertainFields = row.uncertainFields - "voidedVolumeMl"))
                }
                ReviewIntField("RPM (mL)", row.pvrMl, Modifier.weight(1f)) {
                    onChange(row.copy(pvrMl = it, uncertainFields = row.uncertainFields - "pvrMl"))
                }
                ReviewIntField("Sondage", row.catheterVolumeMl, Modifier.weight(1f)) {
                    onChange(row.copy(catheterVolumeMl = it, uncertainFields = row.uncertainFields - "catheterVolumeMl"))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReviewIntField("Boisson (mL)", row.fluidIntakeMl, Modifier.weight(1f)) {
                    onChange(row.copy(fluidIntakeMl = it, uncertainFields = row.uncertainFields - "fluidIntakeMl"))
                }
                OutlinedTextField(
                    value = row.notes.orEmpty(),
                    onValueChange = { onChange(row.copy(notes = it.takeIf { s -> s.isNotBlank() })) },
                    label = { Text("Observations") },
                    singleLine = true,
                    modifier = Modifier.weight(1.6f)
                )
            }
        }
    }
}

@Composable
private fun ReviewIntField(label: String, value: Int?, modifier: Modifier = Modifier, onValue: (Int?) -> Unit) {
    OutlinedTextField(
        value = value?.toString().orEmpty(),
        onValueChange = { raw -> onValue(raw.filter { it.isDigit() }.take(5).toIntOrNull()) },
        label = { Text(label, maxLines = 1) },
        placeholder = { Text("—") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
