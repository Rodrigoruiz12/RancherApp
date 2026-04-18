package com.example.rancherapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.rancherapp.pantallas.CamaraScreen
import com.example.rancherapp.pantallas.FormularioScreen
import com.example.rancherapp.pantallas.PantallaPrincipal
import com.example.rancherapp.ui.theme.RancherAppTheme

// Definimos las rutas posibles de nuestra app
enum class RutasApp { INICIO, CAMARA, FORMULARIO }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RancherAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Esta variable "recuerda" en qué pantalla estamos. Por defecto, en INICIO.
                    var pantallaActual by remember { mutableStateOf(RutasApp.INICIO) }

                    // Este bloque decide qué pantalla dibujar según el estado
                    when (pantallaActual) {
                        RutasApp.INICIO -> {
                            PantallaPrincipal(
                                onIrACamara = { pantallaActual = RutasApp.CAMARA },
                                onIrAFormulario = { pantallaActual = RutasApp.FORMULARIO }
                            )
                        }
                        RutasApp.CAMARA -> {
                            CamaraScreen(
                                onVolver = { pantallaActual = RutasApp.INICIO }
                            )
                        }
                        RutasApp.FORMULARIO -> {
                            FormularioScreen(
                                onVolver = { pantallaActual = RutasApp.INICIO }
                            )
                        }
                    }
                }
            }
        }
    }
}