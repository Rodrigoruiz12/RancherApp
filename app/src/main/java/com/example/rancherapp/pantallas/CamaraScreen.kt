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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.roundToInt

const val FACTOR_CM_POR_PIXEL = 0.2
const val MULTIPLICADOR_2D_A_3D = 2.6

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

    var ptCalculado by remember { mutableDoubleStateOf(0.0) }
    var lcCalculado by remember { mutableDoubleStateOf(0.0) }
    var pesoFinal by remember { mutableIntStateOf(0) }
    var nivelConfianza by remember { mutableFloatStateOf(0f) }
    var vacaEncontrada by remember { mutableStateOf(false) }

    val launcherPermisos = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean -> tienePermisoCamara = isGranted }

    LaunchedEffect(Unit) {
        if (!tienePermisoCamara) launcherPermisos.launch(Manifest.permission.CAMERA)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escáner Bovino (IA Activa)") },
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
                                            scope.launch(Dispatchers.IO) {
                                                try {
                                                    val rawBitmap = image.toBitmap()
                                                    val matrix = Matrix()
                                                    matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())

                                                    val finalBitmap = Bitmap.createScaledBitmap(
                                                        Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true),
                                                        1080, 1920, true
                                                    )

                                                    withContext(Dispatchers.Main) {
                                                        fotoBitmap = finalBitmap
                                                        estaAnalizando = true
                                                    }

                                                    val assetFileDescriptor = context.assets.openFd("yolov8_vaca.tflite")
                                                    val fileInputStream = FileInputStream(assetFileDescriptor.fileDescriptor)
                                                    val fileChannel = fileInputStream.channel
                                                    val tfliteModel = fileChannel.map(FileChannel.MapMode.READ_ONLY, assetFileDescriptor.startOffset, assetFileDescriptor.declaredLength)
                                                    val interpreter = Interpreter(tfliteModel, Interpreter.Options().apply { setNumThreads(4) })

                                                    val scale = Math.min(640f / finalBitmap.width, 640f / finalBitmap.height)
                                                    val scaledWidth = Math.round(finalBitmap.width * scale)
                                                    val scaledHeight = Math.round(finalBitmap.height * scale)

                                                    val scaledBitmap = Bitmap.createScaledBitmap(finalBitmap, scaledWidth, scaledHeight, true)

                                                    val yoloBitmap = Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888)
                                                    val canvas = android.graphics.Canvas(yoloBitmap)
                                                    canvas.drawColor(android.graphics.Color.BLACK)

                                                    val leftOffset = (640f - scaledWidth) / 2f
                                                    val topOffset = (640f - scaledHeight) / 2f
                                                    canvas.drawBitmap(scaledBitmap, leftOffset, topOffset, null)

                                                    val byteBuffer = ByteBuffer.allocateDirect(4 * 640 * 640 * 3)
                                                    byteBuffer.order(ByteOrder.nativeOrder())

                                                    val intValues = IntArray(640 * 640)
                                                    yoloBitmap.getPixels(intValues, 0, 640, 0, 0, 640, 640)

                                                    var pixel = 0
                                                    for (i in 0 until 640) {
                                                        for (j in 0 until 640) {
                                                            val valInt = intValues[pixel++]
                                                            byteBuffer.putFloat(((valInt shr 16) and 0xFF) / 255.0f)
                                                            byteBuffer.putFloat(((valInt shr 8) and 0xFF) / 255.0f)
                                                            byteBuffer.putFloat((valInt and 0xFF) / 255.0f)
                                                        }
                                                    }

                                                    val inputArray = arrayOf<Any>(byteBuffer)
                                                    val outputMap = HashMap<Int, Any>()
                                                    val tensorOutput = Array(1) { Array(37) { FloatArray(8400) } }
                                                    outputMap[0] = tensorOutput

                                                    interpreter.runForMultipleInputsOutputs(inputArray, outputMap)
                                                    interpreter.close()
                                                    fileInputStream.close()

                                                    var maxConfianza = 0f
                                                    var bestIndex = -1

                                                    for (i in 0 until 8400) {
                                                        val confianzaActual = tensorOutput[0][4][i]
                                                        if (confianzaActual > maxConfianza) {
                                                            maxConfianza = confianzaActual
                                                            bestIndex = i
                                                        }
                                                    }

                                                    if (maxConfianza > 0.35f && bestIndex != -1) {
                                                        // Extraemos la salida de YOLO
                                                        val wNormalizado = tensorOutput[0][2][bestIndex]
                                                        val hNormalizado = tensorOutput[0][3][bestIndex]

                                                        // CORRECCIÓN: Si vienen como porcentaje (ej. 0.5), los multiplicamos por 640
                                                        // Si vienen como píxeles reales (ej. 320.0), se quedan igual
                                                        val anchoYOLO = if (wNormalizado <= 2.0f) wNormalizado * 640f else wNormalizado
                                                        val altoYOLO = if (hNormalizado <= 2.0f) hNormalizado * 640f else hNormalizado

                                                        val pixelesAnchoReales = (anchoYOLO / scale).toInt()
                                                        val pixelesAltoReales = (altoYOLO / scale).toInt()

                                                        val largoCentimetros = pixelesAnchoReales * FACTOR_CM_POR_PIXEL
                                                        val altoCentimetros = pixelesAltoReales * FACTOR_CM_POR_PIXEL

                                                        val perimetroCentimetros = altoCentimetros * MULTIPLICADOR_2D_A_3D
                                                        val calculoDeKilos = ((perimetroCentimetros * perimetroCentimetros * largoCentimetros) / 10840).roundToInt()

                                                        withContext(Dispatchers.Main) {
                                                            lcCalculado = (largoCentimetros * 10.0).roundToInt() / 10.0
                                                            ptCalculado = (perimetroCentimetros * 10.0).roundToInt() / 10.0
                                                            pesoFinal = calculoDeKilos
                                                            nivelConfianza = maxConfianza * 100
                                                            vacaEncontrada = true
                                                            estaAnalizando = false
                                                            analisisTerminado = true
                                                        }
                                                    } else {
                                                        withContext(Dispatchers.Main) {
                                                            nivelConfianza = maxConfianza * 100
                                                            vacaEncontrada = false
                                                            estaAnalizando = false
                                                            analisisTerminado = true
                                                        }
                                                    }

                                                } catch (e: Exception) {
                                                    Log.e("CameraX", "Error procesando TFLite: ", e)
                                                } finally {
                                                    image.close()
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
                            Text("Escanear Vaca (IA TFLite)", fontSize = 18.sp)
                        }
                    } else if (estaAnalizando) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Decodificando matriz neuronal...")
                            }
                        }
                    } else if (analisisTerminado) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (vacaEncontrada) {
                                    Text("Resultados IA", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text("Confianza del modelo: ${nivelConfianza.roundToInt()}%", color = Color.Gray, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Largo Detectado (LC): $lcCalculado cm", color = Color.Red, fontSize = 16.sp)
                                    Text("Perímetro Estimado (PT): $ptCalculado cm", color = Color.Blue, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Peso Exacto: $pesoFinal kg", fontSize = 28.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                } else {
                                    Text("Error de Detección", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.Red)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("La IA no logró identificar claramente a una vaca en la imagen.", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    Text("Confianza máxima alcanzada: ${nivelConfianza.roundToInt()}%", color = Color.Gray, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Asegúrate de encuadrarla bien y que haya buena iluminación.", textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 14.sp)
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                OutlinedButton(onClick = {
                                    fotoBitmap = null
                                    analisisTerminado = false
                                }) {
                                    Text("Intentar de nuevo")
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