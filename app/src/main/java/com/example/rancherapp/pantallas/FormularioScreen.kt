package com.example.rancherapp.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.rancherapp.modelos.BovinoData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioScreen(onVolver: () -> Unit) {
    // Estados para cada variable definida en la problemática del proyecto
    var edad by remember { mutableStateOf("") }
    var alimentacion by remember { mutableStateOf("") }
    var ambiente by remember { mutableStateOf("") }
    var estadoSanitario by remember { mutableStateOf("") }
    var raza by remember { mutableStateOf("") }
    var pesoInicial by remember { mutableStateOf("") }
    var cantidad by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Datos del Bovino") },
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
                .padding(16.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Variables de Entrada para el Modelo",
                style = MaterialTheme.typography.titleMedium
            )

            // Edad en Meses
            OutlinedTextField(
                value = edad,
                onValueChange = { edad = it },
                label = { Text("Edad (Meses)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            // Raza
            OutlinedTextField(
                value = raza,
                onValueChange = { raza = it },
                label = { Text("Raza (Angus, Charoline, Limosin, Hereford)") },
                modifier = Modifier.fillMaxWidth()
            )

            // Alimentación
            OutlinedTextField(
                value = alimentacion,
                onValueChange = { alimentacion = it },
                label = { Text("Tipo de Dieta") },
                modifier = Modifier.fillMaxWidth()
            )

            // Ambiente
            OutlinedTextField(
                value = ambiente,
                onValueChange = { ambiente = it },
                label = { Text("Ambiente / Lugar") },
                modifier = Modifier.fillMaxWidth()
            )

            // Estado Sanitario
            OutlinedTextField(
                value = estadoSanitario,
                onValueChange = { estadoSanitario = it },
                label = { Text("Días desde Antiparasitario") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            // Peso Inicial
            OutlinedTextField(
                value = pesoInicial,
                onValueChange = { pesoInicial = it },
                label = { Text("Peso Inicial (Kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            // Cantidad
            OutlinedTextField(
                value = cantidad,
                onValueChange = { cantidad = it },
                label = { Text("Cantidad de Animales") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    // Aquí es donde empaquetarías todo en el objeto BovinoData
                    // para enviarlo al servidor de Node.js
                },
                modifier = Modifier.fillMaxWidth().height(55.dp)
            ) {
                Text("Predecir Peso Final")
            }
        }
    }
}