package com.example.rancherapp.pantallas

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CamaraScreen(onVolver: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var tienePermisoCamara by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }

    val imageCapture = remember { ImageCapture.Builder().build() }
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }
    var flashEncendido by remember { mutableStateOf(false) }

    var fotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var estaAnalizando by remember { mutableStateOf(false) }
    var analisisTerminado by remember { mutableStateOf(false) }

    val ptSimulado = 195.0
    val lcSimulado = 160.0
    val pesoEstimado = ((ptSimulado * ptSimulado * lcSimulado) / 10840).toInt()

    val launcherPermisos = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean -> tienePermisoCamara = isGranted }

    LaunchedEffect(Unit) {
        if (!tienePermisoCamara) launcherPermisos.launch(Manifest.permission.CAMERA)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escáner Bovino") },
                navigationIcon = { TextButton(onClick = onVolver) { Text("< Volver") } },
                actions = {
                    if (fotoBitmap == null) {
                        Button(onClick = {
                            flashEncendido = !flashEncendido
                            cameraControl?.enableTorch(flashEncendido)
                        }) {
                            Text(if (flashEncendido) "Flash: ON" else "Flash: OFF")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color.Black)
        ) {
            if (tienePermisoCamara) {
                if (fotoBitmap == null) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                                try {
                                    cameraProvider.unbindAll()
                                    val camera = cameraProvider.bindToLifecycle(
                                        lifecycleOwner, cameraSelector, preview, imageCapture
                                    )
                                    cameraControl = camera.cameraControl

                                    previewView.setOnTouchListener { _, event ->
                                        if (event.action == MotionEvent.ACTION_DOWN) {
                                            val factory = previewView.meteringPointFactory
                                            val point = factory.createPoint(event.x, event.y)
                                            val action = FocusMeteringAction.Builder(point).build()
                                            cameraControl?.startFocusAndMetering(action)
                                            return@setOnTouchListener true
                                        }
                                        false
                                    }
                                } catch (exc: Exception) {
                                    Log.e("CameraX", "Fallo al vincular la cámara", exc)
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        bitmap = fotoBitmap!!.asImageBitmap(),
                        contentDescription = "Foto capturada",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    drawRect(
                        color = Color.White,
                        topLeft = Offset(canvasWidth * 0.1f, canvasHeight * 0.2f),
                        size = Size(canvasWidth * 0.8f, canvasHeight * 0.5f),
                        style = Stroke(
                            width = 6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(40f, 20f), 0f)
                        )
                    )

                    if (analisisTerminado) {
                        drawRect(
                            color = Color.Green,
                            topLeft = Offset(canvasWidth * 0.12f, canvasHeight * 0.22f),
                            size = Size(canvasWidth * 0.76f, canvasHeight * 0.46f),
                            style = Stroke(width = 8f)
                        )
                        drawLine(
                            color = Color.Red,
                            start = Offset(canvasWidth * 0.12f, canvasHeight * 0.45f),
                            end = Offset(canvasWidth * 0.88f, canvasHeight * 0.45f),
                            strokeWidth = 10f
                        )
                        drawLine(
                            color = Color.Cyan,
                            start = Offset(canvasWidth * 0.35f, canvasHeight * 0.22f),
                            end = Offset(canvasWidth * 0.35f, canvasHeight * 0.68f),
                            strokeWidth = 10f
                        )
                    }
                }

                if (fotoBitmap == null) {
                    Text(
                        text = "Haga que el cuerpo de la vaca llene el marco.\nToque para enfocar.",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 16.dp)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(8.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (fotoBitmap == null) {
                        Button(
                            onClick = {
                                imageCapture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            // MAGIA AQUÍ: Mandamos el cálculo al hilo de fondo (IO)
                                            scope.launch(Dispatchers.IO) {
                                                try {
                                                    val rawBitmap = image.toBitmap()
                                                    val matrix = Matrix()
                                                    matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())

                                                    // Escalar la imagen a la mitad para que no sature la RAM
                                                    val scaledBitmap = Bitmap.createScaledBitmap(rawBitmap, rawBitmap.width / 2, rawBitmap.height / 2, true)
                                                    val finalBitmap = Bitmap.createBitmap(scaledBitmap, 0, 0, scaledBitmap.width, scaledBitmap.height, matrix, true)

                                                    // Volvemos a la pantalla principal para mostrar la foto
                                                    withContext(Dispatchers.Main) {
                                                        fotoBitmap = finalBitmap
                                                        estaAnalizando = true
                                                    }

                                                    // Simulamos tiempo de IA (también en fondo)
                                                    delay(2000)

                                                    // Volvemos a la pantalla para dar los resultados
                                                    withContext(Dispatchers.Main) {
                                                        estaAnalizando = false
                                                        analisisTerminado = true
                                                    }

                                                } catch (e: Exception) {
                                                    Log.e("CameraX", "Error procesando memoria: ", e)
                                                } finally {
                                                    image.close() // Cerramos la imagen para liberar memoria
                                                }
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            Log.e("CameraX", "Fallo al capturar: ${exception.message}")
                                        }
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(60.dp)
                        ) {
                            Text("Capturar y Analizar", fontSize = 18.sp)
                        }
                    } else if (estaAnalizando) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Analizando con YOLOv8...")
                            }
                        }
                    } else if (analisisTerminado) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Resultados Fotogramétricos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Largo (LC): $lcSimulado cm", color = Color.Red)
                                Text("Perímetro (PT): $ptSimulado cm", color = Color.Blue)
                                Text("Peso Final: $pesoEstimado kg", fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))
                                OutlinedButton(onClick = {
                                    fotoBitmap = null
                                    analisisTerminado = false
                                }) {
                                    Text("Escanear otra vaca")
                                }
                            }
                        }
                    }
                }
            } else {
                Text("Se requiere permiso de cámara.", color = Color.White, modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}