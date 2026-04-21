package com.example.rancherapp.pantallas

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CamaraScreen(onVolver: () -> Unit) {
    // Esta variable guardará la foto una vez que la cámara nos la devuelva
    var fotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val context = LocalContext.current

    // Este es el "lanzador" que se comunica con el sistema operativo para abrir la cámara
    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        // Cuando el usuario toma la foto y le da al "check", el resultado cae aquí
        fotoBitmap = bitmap
    }

    // Lanzador 2: Abre la galería de imágenes
    val launcherGaleria = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Convertimos la ruta de la imagen (Uri) en un Bitmap visualizable
            fotoBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, it)
                ImageDecoder.decodeBitmap(source)
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Captura Visual") },
                navigationIcon = {
                    TextButton(onClick = onVolver) { Text("< Volver") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Si ya tenemos una foto, la mostramos en pantalla
            if (fotoBitmap != null) {
                Image(
                    bitmap = fotoBitmap!!.asImageBitmap(),
                    contentDescription = "Fotografía capturada",
                    modifier = Modifier
                        .size(300.dp)
                        .padding(bottom = 16.dp)
                )
                Text("¿La imagen es clara y el animal está completo?")
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                Text("Aún no se ha capturado ninguna fotografía.")
                Spacer(modifier = Modifier.height(32.dp))
            }

            // Fila con los dos botones compartiendo el ancho
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { launcherCamara.launch(null) },
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cámara")
                }

                OutlinedButton(
                    onClick = { launcherGaleria.launch("image/*") }, // Filtramos para que solo muestre fotos
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Galería")
                }
            }
        }
    }
}
