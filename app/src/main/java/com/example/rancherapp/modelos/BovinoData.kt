package com.example.rancherapp.modelos

data class BovinoData(
    val edadMeses: Int,
    val tipoAlimentacion: String,
    val ambiente: String,
    val diasUltimoAntiparasitario: Int,
    val raza: String,
    val pesoInicial: Double,
    val cantidadAnimales: Int
)