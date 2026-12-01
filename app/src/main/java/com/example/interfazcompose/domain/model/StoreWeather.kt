package com.example.interfazcompose.domain.model

// MODELO: clima actual en la tienda, obtenido desde la API externa.
data class StoreWeather(
    val temperature: Double,   // Temperatura en °C.
    val feelsLike: Double,     // Sensación térmica en °C.
    val windSpeed: Double,     // Viento en km/h.
    val weatherCode: Int       // Código WMO del estado del tiempo.
) {

    // DESCRIPCIÓN: traduce el código WMO a un texto corto.
    val description: String
        get() = when (weatherCode) {
            0 -> "Despejado"
            1, 2 -> "Parcialmente nublado"
            3 -> "Nublado"
            45, 48 -> "Niebla"
            in 51..57 -> "Llovizna"
            in 61..67 -> "Lluvia"
            in 71..77 -> "Nieve"
            in 80..82 -> "Chubascos"
            in 85..86 -> "Chubascos de nieve"
            in 95..99 -> "Tormenta"
            else -> "Sin información"
        }

    // LLUVIA: indica si el código corresponde a precipitaciones.
    val isRainy: Boolean
        get() = weatherCode in 51..67 || weatherCode in 80..82 || weatherCode in 95..99

    // CONSEJO: orienta al personal según el clima del momento.
    val staffTip: String
        get() = when {
            isRainy -> "Día de lluvia: se esperan más abrigos y paraguas en los probadores."
            temperature >= 28 -> "Día caluroso: suele aumentar la prueba de ropa liviana."
            temperature <= 10 -> "Día frío: las prendas gruesas alargan el tiempo de uso."
            else -> "Clima templado: afluencia habitual en probadores."
        }
}
