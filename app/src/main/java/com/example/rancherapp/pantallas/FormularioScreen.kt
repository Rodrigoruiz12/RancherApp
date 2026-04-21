package com.example.rancherapp.pantallas

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- LÓGICA DE CÁLCULO (Se mantiene igual, solo cambia el nombre de la especie) ---
fun calcularPesoPorEspecie(tipo: String, pt: Double, lc: Double): Int {
    return when (tipo) {
        "Vacas / Toros" -> ((pt * pt * lc) / 10840).toInt()
        "Caballos" -> ((pt * pt * lc) / 11880).toInt()
        "Ovejas" -> ((pt * pt * lc) / 15140).toInt()
        "Cerdos" -> ((pt * lc) / 142).toInt()
        else -> ((pt * pt * lc) / 10840).toInt()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioScreen(onVolver: () -> Unit) {
    var perimetroToracico by remember { mutableStateOf("") }
    var longitudCuerpo by remember { mutableStateOf("") }

    // --- 1. ESPECIES CON NOMBRES COMUNES ---
    val especies = listOf("Vacas / Toros", "Caballos", "Ovejas", "Cerdos")
    var expandidoEspecie by remember { mutableStateOf(false) }
    var especieSeleccionada by remember { mutableStateOf(especies[0]) }

    // --- 2. RAZAS CON TÉRMINOS CHILENOS ---
    val razasPorEspecie = mapOf(
        "Vacas / Toros" to listOf("Angus", "Hereford", "Clavel (Overo Colorado)", "Holstein (Lechera)", "Jersey", "Mestizo" , "Criollo", "Otro / Desconocido"),
        "Caballos" to listOf("Caballo Chileno (Criollo)", "Fina Sangre (Carreras)", "Cuarto de Milla", "Percherón (Tiro)", "Otro / Desconocido"),
        "Ovejas" to listOf("Cara Negra (Suffolk)", "Corriedale", "Merino", "Mestiza ", "Criolla", "Otro / Desconocido"),
        "Cerdos" to listOf("Cerdo Blanco (Landrace/York)", "Duroc (Colorado)", "Pietrain", "Criollo", "Otro / Desconocido")
    )
    var expandidoRaza by remember { mutableStateOf(false) }
    var razaSeleccionada by remember { mutableStateOf("Mestizo / Criollo") }

    // --- 3. ALIMENTACIÓN (En vez de Dieta) ---
    val tiposAlimentacion = listOf("Solo Pasto", "Engorda (Corral/Granos)", "Mixta (Pasto y Suplemento)", "Otro / Desconocido")
    var expandidoAlimentacion by remember { mutableStateOf(false) }
    var alimentacionSeleccionada by remember { mutableStateOf("Solo Pasto") }

    val scope = rememberCoroutineScope()
    var estaCargando by remember { mutableStateOf(false) }
    var pesoFinalCalculado by remember { mutableStateOf<Int?>(null) }

    if (pesoFinalCalculado != null) {
        // VISTA DE RESULTADOS
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Default.Check, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(100.dp))
            Text("¡Peso Calculado!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(20.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$especieSeleccionada - $razaSeleccionada", style = MaterialTheme.typography.titleMedium)
                    Text("${pesoFinalCalculado} kg", fontSize = 54.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text("Alimentación: $alimentacionSeleccionada", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Button(onClick = { pesoFinalCalculado = null }, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("Nueva Medición") }
        }
    } else {
        // FORMULARIO PRINCIPAL
        Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onVolver) { Icon(Icons.Default.ArrowBack, "Atrás") }
                Text("Ficha del Animal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // SECCIÓN 1: ¿QUÉ ANIMAL ES?
            Text("1. Datos del Animal", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))

            // Dropdown Especie
            ExposedDropdownMenuBox(expanded = expandidoEspecie, onExpandedChange = { expandidoEspecie = !expandidoEspecie }) {
                OutlinedTextField(
                    value = especieSeleccionada, onValueChange = {}, readOnly = true,
                    label = { Text("¿Qué animal es?") }, modifier = Modifier.menuAnchor().fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandidoEspecie) }
                )
                ExposedDropdownMenu(expanded = expandidoEspecie, onDismissRequest = { expandidoEspecie = false }) {
                    especies.forEach { esp ->
                        DropdownMenuItem(text = { Text(esp) }, onClick = {
                            especieSeleccionada = esp
                            razaSeleccionada = if (esp == "Ovejas") "Mestiza / Criolla" else "Mestizo / Criollo"
                            expandidoEspecie = false
                        })
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Dropdown Raza
            ExposedDropdownMenuBox(expanded = expandidoRaza, onExpandedChange = { expandidoRaza = !expandidoRaza }) {
                OutlinedTextField(
                    value = razaSeleccionada, onValueChange = {}, readOnly = true,
                    label = { Text("Raza") }, modifier = Modifier.menuAnchor().fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandidoRaza) }
                )
                ExposedDropdownMenu(expanded = expandidoRaza, onDismissRequest = { expandidoRaza = false }) {
                    razasPorEspecie[especieSeleccionada]?.forEach { rz ->
                        DropdownMenuItem(text = { Text(rz) }, onClick = {
                            razaSeleccionada = rz
                            expandidoRaza = false
                        })
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // SECCIÓN 2: MEDIDAS
            Text("2. Medidas (en centímetros)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = perimetroToracico, onValueChange = { perimetroToracico = it },
                label = { Text("Contorno del Pecho (PT)") }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ej: 195") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = longitudCuerpo, onValueChange = { longitudCuerpo = it },
                label = { Text("Largo del Cuerpo (LC)") }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ej: 150") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // SECCIÓN 3: ALIMENTACIÓN
            Text("3. Alimentación", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))

            ExposedDropdownMenuBox(expanded = expandidoAlimentacion, onExpandedChange = { expandidoAlimentacion = !expandidoAlimentacion }) {
                OutlinedTextField(
                    value = alimentacionSeleccionada, onValueChange = {}, readOnly = true,
                    label = { Text("¿Cómo se alimenta?") }, modifier = Modifier.menuAnchor().fillMaxWidth(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandidoAlimentacion) }
                )
                ExposedDropdownMenu(expanded = expandidoAlimentacion, onDismissRequest = { expandidoAlimentacion = false }) {
                    tiposAlimentacion.forEach { alim ->
                        DropdownMenuItem(text = { Text(alim) }, onClick = {
                            alimentacionSeleccionada = alim
                            expandidoAlimentacion = false
                        })
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    val pt = perimetroToracico.toDoubleOrNull() ?: 0.0
                    val lc = longitudCuerpo.toDoubleOrNull() ?: 0.0
                    scope.launch {
                        estaCargando = true
                        delay(1200)
                        pesoFinalCalculado = calcularPesoPorEspecie(especieSeleccionada, pt, lc)
                        estaCargando = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(60.dp),
                enabled = !estaCargando && perimetroToracico.isNotEmpty() && longitudCuerpo.isNotEmpty()
            ) {
                if (estaCargando) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                else Text("Calcular Peso Ahora", fontSize = 18.sp)
            }
        }
    }
}