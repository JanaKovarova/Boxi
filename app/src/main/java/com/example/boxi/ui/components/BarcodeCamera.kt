package com.example.boxi.ui.components

import android.Manifest
import android.content.Context
import android.util.Log
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageAnalysis.COORDINATE_SYSTEM_VIEW_REFERENCED
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

// Implementacia podla oficialnej Android dokumentacie:
// CameraX architektura (CameraController pristup):
//   https://developer.android.com/media/camera/camerax/architecture
// ML Kit Analyzer (odporucany sposob integracie ML Kit s CameraX):
//   https://developer.android.com/media/camera/camerax/mlkitanalyzer
// ImageAnalysis use case:
//   https://developer.android.com/media/camera/camerax/analyze

// zivy nahlad kamery ktory hlada ciarove a QR kody
// pouziva LifecycleCameraController + MlKitAnalyzer - Google odporucany sposob
@Composable
fun BarcodeCameraView(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onBarcodeDetected: (Barcode) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // rememberUpdatedState - vzdy drzi najaktualnejsiu verziu hodnot
    // bez toho by controller zachytil stare hodnoty pri prvom vytvoreni
    val enabledState = rememberUpdatedState(enabled)
    val callbackState = rememberUpdatedState(onBarcodeDetected)

    // LifecycleCameraController - Google odporucany jednoduchsi pristup
    // "remember" = vytvori sa len raz, prezije rekompozicie
    val cameraController = remember {
        LifecycleCameraController(context).apply {

            // povolime len ImageAnalysis - nepotrebujeme fotenie ani video
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)

            // BarcodeScanner z ML Kit - nastavujeme ktore formaty nas zaujimaju
            val barcodeScanner = BarcodeScanning.getClient(
                BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE, Barcode.FORMAT_EAN_13)
                    .build()
            )

            // MlKitAnalyzer - oficialny sposob integracie ML Kit s CameraX
            // podla: https://developer.android.com/media/camera/camerax/mlkitanalyzer
            // parametre:
            //   listOf(barcodeScanner) = zoznam ML Kit detektorov ktore sa spustia
            //   COORDINATE_SYSTEM_VIEW_REFERENCED = suradnice relativne k PreviewView
            //   executor = vlakno na ktorom sa zavola callback
            setImageAnalysisAnalyzer(
                ContextCompat.getMainExecutor(context),
                MlKitAnalyzer(
                    listOf(barcodeScanner),
                    COORDINATE_SYSTEM_VIEW_REFERENCED,
                    ContextCompat.getMainExecutor(context)
                ) { result ->
                    // result obsahuje vysledky vsetkych detektorov zo zoznamu
                    // getValue(barcodeScanner) = vysledky konkretne pre nas skener
                    // firstOrNull() = vezmi prvy najdeny kod, ak ziadny tak ignoruj
                    val barcode = result?.getValue(barcodeScanner)?.firstOrNull()
                    if (barcode != null && enabledState.value) {
                        callbackState.value(barcode)
                    }
                }
            )
        }
    }

    // prepojime controller so zivotnym cyklom obrazovky
    // kamera sa automaticky zastavi ked obrazovka zmizne a znova nastartuje ked sa vrati
    LaunchedEffect(lifecycleOwner) {
        cameraController.bindToLifecycle(lifecycleOwner)
    }

    // AndroidView - most medzi Compose a klasickym View systemom
    // PreviewView je klasicky Android View - Compose ho nevie vykreslit priamo
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                // controller property prepoji PreviewView s nasim cameraController
                controller = cameraController
            }
        }
    )
}

// BOX QR SCAN VIEW - znovupouzitelny skener QR kodov krabic
// tato cast je vlastna implementacia pre Boxi, nie z dokumentacie
@Composable
fun BoxQrScannerView(
    modifier: Modifier = Modifier,
    label: String = "Naskenujte QR kod krabice",
    enabled: Boolean = true,
    onBoxScanned: (boxCode: String) -> Unit
) {
    // ochrana pred dvojitym skenom - kamera je rychla a mohla by zavolat
    // callback viackrat pre ten isty kod kym UI stihne zareagovat
    var alreadyScanned by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        BarcodeCameraView(
            modifier = Modifier.fillMaxSize(),
            enabled = enabled && !alreadyScanned,
            onBarcodeDetected = { barcode ->
                if (barcode.format == Barcode.FORMAT_QR_CODE && !alreadyScanned && enabled) {
                    val boxCode = barcode.rawValue ?: ""
                    if (boxCode.isNotBlank()) {
                        alreadyScanned = true
                        onBoxScanned(boxCode)
                    }
                }
            }
        )

        // pokyn pre pouzivatela - pruh hore cez kameru
        Text(
            text = label,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(Color(0x99000000))
                .padding(16.dp)
        )
    }
}

