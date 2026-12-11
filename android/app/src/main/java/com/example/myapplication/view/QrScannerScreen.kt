
package com.example.myapplication.view

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerScreen(
    onVolverClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val fondo = Color(0xFF101010)
    val tarjeta = Color(0xFF292929)
    val amarillo = Color(0xFFF2C14E)
    val blanco = Color.White
    val gris = Color(0xFFBDBDBD)

    var resultadoQr by remember {
        mutableStateOf("Esperando código QR...")
    }

    var tienePermiso by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val solicitarPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        tienePermiso = concedido
    }

    val scanner = remember {
        BarcodeScanning.getClient()
    }

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(scanner) {
        onDispose {
            scanner.close()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(fondo)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            text = "ESCANEAR CÓDIGO QR",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = amarillo,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "Apunta la cámara hacia un código QR.",
            color = gris,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(tarjeta)
                .border(
                    width = 2.dp,
                    color = amarillo,
                    shape = RoundedCornerShape(20.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (tienePermiso) {
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "CÁMARA DESACTIVADA",
                        color = amarillo,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Necesitamos permiso para utilizar la cámara y escanear códigos QR.",
                        color = blanco,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = {
                            solicitarPermiso.launch(
                                Manifest.permission.CAMERA
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = amarillo,
                            contentColor = fondo
                        )
                    ) {
                        Text(
                            text = "Permitir cámara",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = tarjeta
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Text(
                    text = "RESULTADO DEL ESCANEO",
                    color = amarillo,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = resultadoQr,
                    color = blanco
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onVolverClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = amarillo,
                contentColor = fondo
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Volver a Home",
                fontWeight = FontWeight.Bold
            )
        }
    }

    // INICIAR Y DETENER LA CÁMARA SEGÚN LA PANTALLA
    if (tienePermiso) {
        DisposableEffect(
            context,
            lifecycleOwner,
            previewView,
            scanner
        ) {
            val cameraProviderFuture =
                ProcessCameraProvider.getInstance(context)

            val executor =
                ContextCompat.getMainExecutor(context)

            var cameraProvider: ProcessCameraProvider? = null
            var imageAnalysis: ImageAnalysis? = null
            var activo = true

            val listener = Runnable {
                if (activo) {
                    try {
                        val provider = cameraProviderFuture.get()
                        cameraProvider = provider

                        val preview = Preview.Builder()
                            .build()
                            .also {
                                it.setSurfaceProvider(
                                    previewView.surfaceProvider
                                )
                            }

                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(
                                ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                            )
                            .build()

                        imageAnalysis = analysis

                        analysis.setAnalyzer(executor) { imageProxy ->
                            val mediaImage = imageProxy.image

                            if (mediaImage == null) {
                                imageProxy.close()
                            } else {
                                val inputImage =
                                    InputImage.fromMediaImage(
                                        mediaImage,
                                        imageProxy.imageInfo.rotationDegrees
                                    )

                                scanner.process(inputImage)
                                    .addOnSuccessListener { codigos ->
                                        if (activo) {
                                            val qr = codigos.firstOrNull {
                                                it.format ==
                                                        Barcode.FORMAT_QR_CODE
                                            }

                                            if (qr != null) {
                                                resultadoQr =
                                                    qr.rawValue
                                                        ?: "Código QR sin contenido"
                                            }
                                        }
                                    }
                                    .addOnFailureListener {
                                        if (activo) {
                                            resultadoQr =
                                                "Error al analizar el código QR."
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            }
                        }

                        provider.unbindAll()

                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    } catch (e: Exception) {
                        if (activo) {
                            resultadoQr =
                                "No se pudo iniciar la cámara."
                        }
                    }
                }
            }

            cameraProviderFuture.addListener(
                listener,
                executor
            )

            onDispose {
                activo = false
                imageAnalysis?.clearAnalyzer()
                cameraProvider?.unbindAll()
            }
        }
    }
}
