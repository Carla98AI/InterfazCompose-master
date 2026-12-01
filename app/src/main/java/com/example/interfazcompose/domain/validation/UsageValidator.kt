package com.example.interfazcompose.domain.validation

import java.util.Calendar

// HORAS: convierte entre texto "HH:mm" y milisegundos de un día.
object UsageTime {

    // PARSE: devuelve (hora, minuto) o null si el texto no es una hora válida.
    fun parse(text: String): Pair<Int, Int>? {
        val parts = text.trim().split(":")
        if (parts.size != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (parts[1].length != 2 || hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    // A MILISEGUNDOS: combina el día indicado con una hora "HH:mm".
    fun toMillis(dayMillis: Long, text: String): Long? {
        val (hour, minute) = parse(text) ?: return null
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = dayMillis
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    // A TEXTO: muestra una hora guardada como "HH:mm".
    fun format(millis: Long): String {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = millis
        return "%02d:%02d".format(
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE)
        )
    }

    // ENTRADA: deja solo dígitos y agrega los dos puntos mientras se escribe.
    // "1430" se muestra como "14:30".
    fun formatInput(text: String): String {
        val digits = text.filter(Char::isDigit).take(4)
        return if (digits.length > 2) "${digits.take(2)}:${digits.drop(2)}" else digits
    }

    // INICIO DEL DÍA: medianoche del día al que pertenece la fecha.
    fun startOfDay(millis: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = millis
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    // SUMAR DÍAS: avanza o retrocede días completos.
    fun addDays(millis: Long, days: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = millis
        calendar.add(Calendar.DAY_OF_MONTH, days)
        return calendar.timeInMillis
    }
}

// VALIDADOR: reglas del formulario para agregar o corregir un registro del historial.
// Está separado de Compose para poder probarlo con pruebas unitarias.
class UsageValidator {

    // Devuelve un mapa campo -> mensaje. Si está vacío, el formulario es válido.
    fun validate(
        roomId: Int?,           // Probador elegido; puede ser null.
        itemCountText: String,  // Cantidad escrita por el usuario.
        category: String,       // Categoría seleccionada.
        entryText: String,      // Hora de entrada "HH:mm".
        exitText: String,       // Hora de salida "HH:mm".
        requireExit: Boolean    // false cuando el uso sigue abierto.
    ): Map<String, String> {
        val errors = mutableMapOf<String, String>()

        if (roomId == null)
            errors["room"] = "Selecciona un probador."

        val items = itemCountText.toIntOrNull()
        if (items == null || items !in 1..12)
            errors["items"] = "Ingresa entre 1 y 12 prendas."

        if (category.isBlank())
            errors["category"] = "Selecciona una categoría."

        val entry = UsageTime.parse(entryText)
        if (entry == null)
            errors["entry"] = "Usa el formato HH:mm, por ejemplo 14:30."

        if (requireExit) {
            val exit = UsageTime.parse(exitText)
            if (exit == null) {
                errors["exit"] = "Usa el formato HH:mm, por ejemplo 15:05."
            } else if (entry != null) {
                val entryMinutes = entry.first * 60 + entry.second
                val exitMinutes = exit.first * 60 + exit.second
                if (exitMinutes < entryMinutes)
                    errors["exit"] = "La salida no puede ser anterior a la entrada."
            }
        }

        return errors
    }
}
