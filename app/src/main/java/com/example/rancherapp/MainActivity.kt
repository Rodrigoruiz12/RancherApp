package com.example.rancherapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
        enableEdgeToEdge()
        setContent {
            RancherAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var pantallaActual by remember { mutableStateOf(RutasApp.INICIO) }

                    BackHandler(enabled = pantallaActual != RutasApp.INICIO) {
                        pantallaActual = RutasApp.INICIO
                    }

                    AnimatedContent(
                        targetState = pantallaActual,
                        transitionSpec = {
                            if (targetState == RutasApp.INICIO) {
                                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { -it / 6 }) togetherWith
                                    (fadeOut(tween(200)) + slideOutHorizontally(tween(240)) { it / 6 })
                            } else {
                                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 6 }) togetherWith
                                    (fadeOut(tween(200)) + slideOutHorizontally(tween(240)) { -it / 6 })
                            }
                        },
                        label = "navegacion_app"
                    ) { ruta ->
                        when (ruta) {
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
}
