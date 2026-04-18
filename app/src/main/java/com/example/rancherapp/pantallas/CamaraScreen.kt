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
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CamaraScreen(onVolver: () -> Unit) {
    // Esta variable guardará la foto una vez que la cámara nos la devuelva
    var fotoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Este es el "lanzador" que se comunica con el sistema operativo para abrir la cámara
    val launcherCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        // Cuando el usuario toma la foto y le da al "check", el resultado cae aquí
        fotoBitmap = bitmap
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

            // Botón para abrir la cámara
            Button(
                onClick = { launcherCamara.launch(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp)
            ) {
                Text(if (fotoBitmap == null) "Abrir Cámara" else "Tomar Foto de Nuevo")
            }
        }
    }
}