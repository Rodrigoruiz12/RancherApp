package com.example.rancherapp.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPrincipal(onIrACamara: () -> Unit, onIrAFormulario: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rancher San Vicente") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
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
            Text(
                text = "Bienvenido al sistema de pesaje",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(40.dp))

            Button(
                onClick = onIrACamara, // Conectamos la acción aquí
                modifier = Modifier.fillMaxWidth().height(55.dp)
            ) {
                Text("Paso 1: Capturar Fotografía")
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onIrAFormulario, // Conectamos la acción aquí
                modifier = Modifier.fillMaxWidth().height(55.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("Paso 2: Ingresar Datos Zootécnicos")
            }
        }
    }
}