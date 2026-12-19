package com.example.scanner

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFloorColors
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun BarcodeScannerOverlay(
    title: String,
    subtitle: String,
    onBarcodeScanned: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val floorColors = LocalFloorColors.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var manualBarcode by remember { mutableStateOf("") }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF101317)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            if (hasCameraPermission && cameraError == null) {
                val hasDelivered = remember { AtomicBoolean(false) }
                val barcodeScanner = remember {
                    val options = BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(
                            Barcode.FORMAT_EAN_13,
                            Barcode.FORMAT_EAN_8,
                            Barcode.FORMAT_UPC_A,
                            Barcode.FORMAT_UPC_E,
                            Barcode.FORMAT_CODE_128,
                            Barcode.FORMAT_CODE_39
                        )
                        .build()
                    BarcodeScanning.getClient(options)
                }

                val cameraController = remember {
                    LifecycleCameraController(context)
                }

                DisposableEffect(lifecycleOwner, cameraController, barcodeScanner) {
                    val mainExecutor = ContextCompat.getMainExecutor(context)
                    try {
                        cameraController.setImageAnalysisAnalyzer(
                            mainExecutor,
                            MlKitAnalyzer(
                                listOf(barcodeScanner),
                                COORDINATE_SYSTEM_VIEW_REFERENCED,
                                mainExecutor
                            ) { result ->
                                val barcodes = result?.getValue(barcodeScanner)
                                val raw = barcodes
                                    ?.firstOrNull { !it.rawValue.isNullOrBlank() }
                                    ?.rawValue
                                    ?.trim()
                                if (!raw.isNullOrBlank() && hasDelivered.compareAndSet(false, true)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onBarcodeScanned(raw)
                                }
                            }
                        )
                        cameraController.bindToLifecycle(lifecycleOwner)
                    } catch (e: Exception) {
                        cameraError = e.localizedMessage ?: "Camera unavailable on this device."
                    }

                    onDispose {
                        cameraController.clearImageAnalysisAnalyzer()
                        cameraController.unbind()
                        barcodeScanner.close()
                    }
                }

                LaunchedEffect(torchEnabled) {
                    runCatching { cameraController.enableTorch(torchEnabled) }
                }

                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            controller = cameraController
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                ScannerReticleOverlay(accentColor = floorColors.accentAmber)
            } else {
                // Permission denied or camera unavailable fallback UI
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 420.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = floorColors.accentAmber.copy(alpha = 0.16f),
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = "Camera access",
                                tint = floorColors.accentAmber,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Text(
                        text = if (cameraError != null) "Camera Unavailable" else "Camera Permission Needed",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = cameraError
                            ?: "Allow camera access to scan shoebox EAN/UPC barcodes, or type a barcode below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB7C0CB),
                        textAlign = TextAlign.Center
                    )

                    if (cameraError == null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = floorColors.accentAmber,
                                    contentColor = floorColors.onAccentAmber
                                ),
                                modifier = Modifier.testTag("grant_camera_button")
                            ) {
                                Text("Allow Camera")
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    context.startActivity(intent)
                                }
                            ) {
                                Text("Settings", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD0D6DE)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasCameraPermission && cameraError == null) {
                        FilledTonalIconButton(
                            onClick = { torchEnabled = !torchEnabled },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (torchEnabled) floorColors.accentAmber else Color(0xAA22272E),
                                contentColor = if (torchEnabled) floorColors.onAccentAmber else Color.White
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("scanner_torch_button")
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                contentDescription = if (torchEnabled) "Turn off flash" else "Turn on flash"
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = onDismiss,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color(0xAA22272E),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("scanner_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close scanner"
                        )
                    }
                }
            }

            // Bottom manual EAN/UPC entry fallback card
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xEE1D2228),
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Align shoebox EAN / UPC inside frame, or enter manually",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD2D8E0)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualBarcode,
                            onValueChange = { manualBarcode = it },
                            placeholder = {
                                Text(
                                    text = "e.g. 8904092001093",
                                    color = Color(0xFF8C95A1)
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = Color.White
                            ),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    val code = manualBarcode.trim()
                                    if (code.isNotEmpty()) onBarcodeScanned(code)
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = floorColors.accentAmber,
                                unfocusedBorderColor = Color(0xFF47505C),
                                cursorColor = floorColors.accentAmber,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_barcode_input")
                        )

                        Button(
                            onClick = {
                                val code = manualBarcode.trim()
                                if (code.isNotEmpty()) onBarcodeScanned(code)
                            },
                            enabled = manualBarcode.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = floorColors.accentAmber,
                                contentColor = floorColors.onAccentAmber
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("manual_barcode_submit")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Use", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerReticleOverlay(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
    val lineProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_progress"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        // Dim surround
        drawRect(color = Color(0x880D1014))

        val boxWidth = (size.width * 0.78f).coerceAtMost(360.dp.toPx())
        val boxHeight = (boxWidth * 0.56f).coerceAtMost(210.dp.toPx())
        val left = (size.width - boxWidth) / 2f
        val top = (size.height - boxHeight) / 2f - 36.dp.toPx()
        val cornerRadius = 18.dp.toPx()

        // Cut out transparent viewfinder window
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        // Subtle outer border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
        )

        // Amber corner brackets
        val stroke = 4.dp.toPx()
        val arm = 26.dp.toPx()

        // Top-left
        drawLine(accentColor, Offset(left, top + arm), Offset(left, top), stroke, StrokeCap.Round)
        drawLine(accentColor, Offset(left, top), Offset(left + arm, top), stroke, StrokeCap.Round)
        // Top-right
        drawLine(accentColor, Offset(left + boxWidth - arm, top), Offset(left + boxWidth, top), stroke, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxWidth, top), Offset(left + boxWidth, top + arm), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(accentColor, Offset(left, top + boxHeight - arm), Offset(left, top + boxHeight), stroke, StrokeCap.Round)
        drawLine(accentColor, Offset(left, top + boxHeight), Offset(left + arm, top + boxHeight), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(accentColor, Offset(left + boxWidth - arm, top + boxHeight), Offset(left + boxWidth, top + boxHeight), stroke, StrokeCap.Round)
        drawLine(accentColor, Offset(left + boxWidth, top + boxHeight - arm), Offset(left + boxWidth, top + boxHeight), stroke, StrokeCap.Round)

        // Animated laser line
        val scanY = top + boxHeight * lineProgress
        drawLine(
            color = accentColor.copy(alpha = 0.9f),
            start = Offset(left + 16.dp.toPx(), scanY),
            end = Offset(left + boxWidth - 16.dp.toPx(), scanY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
