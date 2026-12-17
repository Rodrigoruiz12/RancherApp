package com.example.rancherapp.pantallas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// --- LÓGICA DE CÁLCULO (Se mantiene exactamente igual) ---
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
    var especieSeleccionada by remember { mutableStateOf(especies[0]) }

    // --- 2. RAZAS CON TÉRMINOS CHILENOS ---
    val razasPorEspecie = mapOf(
        "Vacas / Toros" to listOf("Angus", "Hereford", "Clavel (Overo Colorado)", "Holstein (Lechera)", "Jersey", "Mestizo", "Criollo", "Otro / Desconocido"),
        "Caballos" to listOf("Caballo Chileno (Criollo)", "Fina Sangre (Carreras)", "Cuarto de Milla", "Percherón (Tiro)", "Otro / Desconocido"),
        "Ovejas" to listOf("Cara Negra (Suffolk)", "Corriedale", "Merino", "Mestiza ", "Criolla", "Otro / Desconocido"),
        "Cerdos" to listOf("Cerdo Blanco (Landrace/York)", "Duroc (Colorado)", "Pietrain", "Criollo", "Otro / Desconocido")
    )
    var expandidoRaza by remember { mutableStateOf(false) }
    var razaSeleccionada by remember { mutableStateOf("Mestizo") }

    // --- 3. ALIMENTACIÓN ---
    val tiposAlimentacion = listOf("Solo Pasto", "Engorda (Corral/Granos)", "Mixta (Pasto y Suplemento)", "Otro / Desconocido")
    var expandidoAlimentacion by remember { mutableStateOf(false) }
    var alimentacionSeleccionada by remember { mutableStateOf("Solo Pasto") }

    val scope = rememberCoroutineScope()
    var estaCargando by remember { mutableStateOf(false) }
    var pesoFinalCalculado by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (pesoFinalCalculado != null) "Resultado del Pesaje" else "Ficha del Animal",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { paddingValues ->
        if (pesoFinalCalculado != null) {
            // VISTA DE RESULTADOS MODERNIZADA
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "¡Peso Calculado!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Estimación según fórmula zoométrica",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "$especieSeleccionada · ${razaSeleccionada.trim()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${pesoFinalCalculado}",
                                fontSize = 60.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "kg",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DatoResumen("Contorno (PT)", "${perimetroToracico.trim()} cm")
                            DatoResumen("Largo (LC)", "${longitudCuerpo.trim()} cm")
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Alimentación: $alimentacionSeleccionada",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = { pesoFinalCalculado = null },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Nueva Medición", style = MaterialTheme.typography.titleMedium)
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onVolver,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Volver al Inicio", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            // FORMULARIO PRINCIPAL MODERNIZADO
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(2.dp))

                // SECCIÓN 1: ESPECIE Y RAZA
                SeccionCard(
                    titulo = "1. Datos del Animal",
                    icono = Icons.Default.Pets
                ) {
                    Text(
                        text = "¿Qué especie deseas pesar?",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // Selector visual en grilla 2x2
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        especies.chunked(2).forEach { fila ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                fila.forEach { esp ->
                                    val seleccionada = esp == especieSeleccionada
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (seleccionada) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        },
                                        border = BorderStroke(
                                            width = if (seleccionada) 1.5.dp else 1.dp,
                                            color = if (seleccionada) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                especieSeleccionada = esp
                                                val listaRazas = razasPorEspecie[esp].orEmpty()
                                                razaSeleccionada = listaRazas.firstOrNull {
                                                    it.contains("Mestiz", ignoreCase = true) ||
                                                        it.contains("Crioll", ignoreCase = true)
                                                } ?: listaRazas.firstOrNull() ?: "Otro / Desconocido"
                                            }
                                    ) {
                                        Text(
                                            text = esp,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (seleccionada) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dropdown Raza
                    ExposedDropdownMenuBox(
                        expanded = expandidoRaza,
                        onExpandedChange = { expandidoRaza = !expandidoRaza }
                    ) {
                        OutlinedTextField(
                            value = razaSeleccionada,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Raza") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth(),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandidoRaza) }
                        )
                        ExposedDropdownMenu(
                            expanded = expandidoRaza,
                            onDismissRequest = { expandidoRaza = false }
                        ) {
                            razasPorEspecie[especieSeleccionada]?.forEach { rz ->
                                DropdownMenuItem(
                                    text = { Text(rz.trim()) },
                                    onClick = {
                                        razaSeleccionada = rz
                                        expandidoRaza = false
                                    }
                                )
                            }
                        }
                    }
                }

                // SECCIÓN 2: MEDIDAS
                SeccionCard(
                    titulo = "2. Medidas (en centímetros)",
                    icono = Icons.Default.Straighten
                ) {
                    OutlinedTextField(
                        value = perimetroToracico,
                        onValueChange = { perimetroToracico = it },
                        label = { Text("Contorno del Pecho (PT)") },
                        placeholder = { Text("Ej: 195") },
                        suffix = { Text("cm") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = longitudCuerpo,
                        onValueChange = { longitudCuerpo = it },
                        label = { Text("Largo del Cuerpo (LC)") },
                        placeholder = { Text("Ej: 150") },
                        suffix = { Text("cm") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }

                // SECCIÓN 3: ALIMENTACIÓN
                SeccionCard(
                    titulo = "3. Alimentación",
                    icono = Icons.Default.Restaurant
                ) {
                    ExposedDropdownMenuBox(
                        expanded = expandidoAlimentacion,
                        onExpandedChange = { expandidoAlimentacion = !expandidoAlimentacion }
                    ) {
                        OutlinedTextField(
                            value = alimentacionSeleccionada,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("¿Cómo se alimenta?") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth(),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandidoAlimentacion) }
                        )
                        ExposedDropdownMenu(
                            expanded = expandidoAlimentacion,
                            onDismissRequest = { expandidoAlimentacion = false }
                        ) {
                            tiposAlimentacion.forEach { alim ->
                                DropdownMenuItem(
                                    text = { Text(alim) },
                                    onClick = {
                                        alimentacionSeleccionada = alim
                                        expandidoAlimentacion = false
                                    }
                                )
                            }
                        }
                    }
                }

                // BOTÓN CALCULAR
                Button(
                    onClick = {
                        val pt = perimetroToracico.replace(',', '.').toDoubleOrNull() ?: 0.0
                        val lc = longitudCuerpo.replace(',', '.').toDoubleOrNull() ?: 0.0
                        scope.launch {
                            estaCargando = true
                            delay(1200)
                            pesoFinalCalculado = calcularPesoPorEspecie(especieSeleccionada, pt, lc)
                            estaCargando = false
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    enabled = !estaCargando && perimetroToracico.isNotBlank() && longitudCuerpo.isNotBlank()
                ) {
                    if (estaCargando) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    } else {
                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Calcular Peso Ahora", style = MaterialTheme.typography.titleMedium)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SeccionCard(
    titulo: String,
    icono: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun DatoResumen(etiqueta: String, valor: String) {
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
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
