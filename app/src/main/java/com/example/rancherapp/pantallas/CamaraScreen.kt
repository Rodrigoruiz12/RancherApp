package com.example.rancherapp.pantallas

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.rancherapp.ui.theme.EmeraldAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.roundToInt

// =========================================================
// CONSTANTES ZOOTÉCNICAS CALIBRADAS CON DATOS REALES
// =========================================================
// Asumimos que la foto de la Vaca 206 (0.22) fue tomada a los 3 metros correctos.
const val FACTOR_CM_POR_PIXEL = 0.22
// Promedio exacto de tus 9 medidas (Circunferencia / Altura)
const val MULTIPLICADOR_2D_A_3D = 1.46
// Divisor empírico de tu ganado (Reemplaza los 10840 de los libros que daba sobrepeso)
const val DIVISOR_PESO = 12393.0
// =========================================================

// Función auxiliar para convertir imagen de galería a Bitmap
fun uriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (e: Exception) {
        Log.e("Galeria", "Error cargando imagen: ", e)
        null
    }
}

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

    // VARIABLES PARA EL MODO CALIBRACIÓN
    var pixelesAnchoRaw by remember { mutableIntStateOf(0) }
    var pixelesAltoRaw by remember { mutableIntStateOf(0) }

    // =========================================================================
    // FUNCIÓN CENTRALIZADA DE IA (Sin cambios en lógica ni modelo)
    // =========================================================================
    suspend fun procesarImagenConIA(finalBitmap: Bitmap, ctx: Context) {
        withContext(Dispatchers.Main) {
            fotoBitmap = finalBitmap
            estaAnalizando = true
        }

        try {
            val assetFileDescriptor = ctx.assets.openFd("yolov8_vaca.tflite")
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
                val wNormalizado = tensorOutput[0][2][bestIndex]
                val hNormalizado = tensorOutput[0][3][bestIndex]

                val anchoYOLO = if (wNormalizado <= 2.0f) wNormalizado * 640f else wNormalizado
                val altoYOLO = if (hNormalizado <= 2.0f) hNormalizado * 640f else hNormalizado

                val pixelesAnchoReales = (anchoYOLO / scale).toInt()
                val pixelesAltoReales = (altoYOLO / scale).toInt()

                val largoCentimetros = pixelesAnchoReales * FACTOR_CM_POR_PIXEL
                val altoCentimetros = pixelesAltoReales * FACTOR_CM_POR_PIXEL

                // Usamos la nueva constante 1.46
                val perimetroCentimetros = altoCentimetros * MULTIPLICADOR_2D_A_3D

                // Usamos EL NUEVO DIVISOR EMPÍRICO 12393.0
                val calculoDeKilos = ((perimetroCentimetros * perimetroCentimetros * largoCentimetros) / DIVISOR_PESO).roundToInt()

                withContext(Dispatchers.Main) {
                    pixelesAnchoRaw = pixelesAnchoReales
                    pixelesAltoRaw = pixelesAltoReales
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
            Log.e("CameraX", "Error procesando IA: ", e)
            withContext(Dispatchers.Main) {
                estaAnalizando = false
            }
        }
    }
    // =========================================================================

    val launcherPermisos = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean -> tienePermisoCamara = isGranted }

    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val rawBitmap = uriToBitmap(context, uri)
                if (rawBitmap != null) {
                    val scaleRatio = if (rawBitmap.width > 2000) 2000f / rawBitmap.width else 1f
                    val finalBitmap = if (scaleRatio < 1f) {
                        Bitmap.createScaledBitmap(rawBitmap, (rawBitmap.width * scaleRatio).toInt(), (rawBitmap.height * scaleRatio).toInt(), true)
                    } else rawBitmap

                    procesarImagenConIA(finalBitmap, context)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!tienePermisoCamara) launcherPermisos.launch(Manifest.permission.CAMERA)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (tienePermisoCamara) {
            // Vista previa de cámara en vivo o imagen capturada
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

                // Visor moderno con esquinas de escáner
                VisorEscanerOverlay(modifier = Modifier.fillMaxSize())
            } else {
                Image(
                    bitmap = fotoBitmap!!.asImageBitmap(),
                    contentDescription = "Foto capturada",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Barra superior flotante estilo visor moderno
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.52f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EmeraldAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "IA YOLOv8 · Activa",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }

                if (fotoBitmap == null) {
                    Surface(
                        color = if (flashEncendido) Color(0xFFD97706).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.52f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        IconButton(onClick = {
                            flashEncendido = !flashEncendido
                            cameraControl?.enableTorch(flashEncendido)
                        }) {
                            Icon(
                                imageVector = if (flashEncendido) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Alternar flash",
                                tint = Color.White
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // Guía de encuadre sobre la cámara en vivo
            if (fotoBitmap == null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.52f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 74.dp)
                ) {
                    Text(
                        text = "Encuadra al animal de perfil a ~3 metros",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Controles inferiores / Resultados
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                if (fotoBitmap == null) {
                    // Dock moderno de captura
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Botón Galería
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { launcherGaleria.launch("image/*") }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = "Cargar JPG",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Galería",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }

                            // Botón Obturador Principal (Cámara 3m)
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, Color.White, CircleShape)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldAccent)
                                    .clickable {
                                        imageCapture.takePicture(
                                            ContextCompat.getMainExecutor(context),
                                            object : ImageCapture.OnImageCapturedCallback() {
                                                override fun onCaptureSuccess(image: ImageProxy) {
                                                    scope.launch(Dispatchers.IO) {
                                                        val rawBitmap = image.toBitmap()
                                                        val matrix = Matrix()
                                                        matrix.postRotate(image.imageInfo.rotationDegrees.toFloat())
                                                        val rotatedBitmap = Bitmap.createBitmap(
                                                            rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
                                                        )
                                                        image.close()
                                                        procesarImagenConIA(rotatedBitmap, context)
                                                    }
                                                }

                                                override fun onError(exception: ImageCaptureException) {
                                                    Log.e("CameraX", "Fallo al capturar", exception)
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Capturar fotografía",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            // Indicador de distancia calibrada
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "3m",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Distancia",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                } else if (estaAnalizando) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Decodificando matriz neuronal...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Calculando dimensiones con YOLOv8",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else if (analisisTerminado) {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (vacaEncontrada) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Resultados IA",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "Confianza ${nivelConfianza.roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = "PESO ESTIMADO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "$pesoFinal",
                                        fontSize = 48.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "kg",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Grilla de métricas detectadas
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp, horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        MetricaCamara("Largo (LC)", "$lcCalculado cm")
                                        MetricaCamara("Perímetro (PT)", "$ptCalculado cm")
                                        MetricaCamara("Píxeles IA", "${pixelesAnchoRaw}×${pixelesAltoRaw}")
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "No se detectó un bovino",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.error
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "La IA no logró identificar claramente a una vaca en la imagen.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Confianza máxima alcanzada: ${nivelConfianza.roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Button(
                                onClick = {
                                    fotoBitmap = null
                                    analisisTerminado = false
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (vacaEncontrada) "Escanear otro animal" else "Intentar de nuevo",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Pantalla cuando falta permiso de cámara
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1A241E),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(EmeraldAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Permiso de cámara requerido",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Necesitamos acceso a la cámara para capturar fotografías y estimar el peso con IA.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { launcherPermisos.launch(Manifest.permission.CAMERA) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("Conceder permiso")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onVolver,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Volver", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisorEscanerOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val left = size.width * 0.08f
        val top = size.height * 0.22f
        val right = size.width * 0.92f
        val bottom = size.height * 0.68f
        val cornerLen = 42.dp.toPx()
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

        // Esquina superior izquierda
        drawPath(
            path = Path().apply {
                moveTo(left, top + cornerLen)
                lineTo(left, top)
                lineTo(left + cornerLen, top)
            },
            color = EmeraldAccent,
            style = stroke
        )
        // Esquina superior derecha
        drawPath(
            path = Path().apply {
                moveTo(right - cornerLen, top)
                lineTo(right, top)
                lineTo(right, top + cornerLen)
            },
            color = EmeraldAccent,
            style = stroke
        )
        // Esquina inferior izquierda
        drawPath(
            path = Path().apply {
                moveTo(left, bottom - cornerLen)
                lineTo(left, bottom)
                lineTo(left + cornerLen, bottom)
            },
            color = EmeraldAccent,
            style = stroke
        )
        // Esquina inferior derecha
        drawPath(
            path = Path().apply {
                moveTo(right - cornerLen, bottom)
                lineTo(right, bottom)
                lineTo(right, bottom - cornerLen)
            },
            color = EmeraldAccent,
            style = stroke
        )

        // Cruz sutil de referencia en el centro
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        val cross = 10.dp.toPx()
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(cx - cross, cy),
            end = Offset(cx + cross, cy),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.45f),
            start = Offset(cx, cy - cross),
            end = Offset(cx, cy + cross),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun MetricaCamara(etiqueta: String, valor: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valor,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}
