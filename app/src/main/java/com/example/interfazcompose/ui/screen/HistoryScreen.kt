package com.example.interfazcompose.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.RoomPreferences
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.interfazcompose.data.local.RoomUsageEntity
import com.example.interfazcompose.domain.model.FittingRoom
import com.example.interfazcompose.domain.validation.UsageTime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ARCHIVO: HistoryScreen.kt
// FUNCIÓN: pantalla del historial con su CRUD completo.
// Cada utilización es un registro propio: se puede consultar por día,
// agregar un uso anterior, corregirlo y eliminarlo.
// CONEXIÓN: HomeScreen.kt la muestra; FittingRoomViewModel.kt ejecuta las acciones.

// CATEGORÍAS: opciones del formulario, las mismas de la asignación.
internal val USAGE_CATEGORIES = listOf("Vestuario", "Calzado", "Accesorios")

// PANTALLA: historial del día seleccionado.
@Composable
internal fun HistoryScreen(
    rooms: List<FittingRoom>, // Probadores, para mostrar su nombre.
    history: List<RoomUsageEntity>, // Usos del día seleccionado.
    selectedDay: Long, // Día que se está revisando.
    isToday: Boolean, // true si el día seleccionado es hoy.
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onAdd: () -> Unit, // CREATE
    onEdit: (RoomUsageEntity) -> Unit, // UPDATE
    onDelete: (RoomUsageEntity) -> Unit // DELETE
) {
    val dayFormat = remember { SimpleDateFormat("EEEE dd/MM/yyyy", Locale("es", "CL")) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // DÍA: navegación entre fechas del historial.
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPreviousDay) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Día anterior")
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        if (isToday) "Hoy" else "Historial",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        dayFormat.format(Date(selectedDay)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onNextDay, enabled = !isToday) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Día siguiente")
                }
            }
        }

        // CREATE: botón para registrar un uso anterior.
        item {
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                enabled = rooms.isNotEmpty()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("Agregar registro")
            }
        }

        item {
            Text(
                "Registros del día: ${history.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (history.isEmpty()) {
            item {
                Text(
                    "No hay utilizaciones registradas en esta fecha.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // READ: una tarjeta por cada utilización.
        items(history, key = { "usage_${it.id}" }) { usage ->
            val roomName = rooms.firstOrNull { it.id == usage.roomId }?.name
                ?: "Probador ${usage.roomId}"
            val isOpen = usage.exitTime == null

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(roomName, fontWeight = FontWeight.Bold)
                            Text(
                                "Registro N.º ${usage.id}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // UPDATE
                        IconButton(onClick = { onEdit(usage) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Corregir registro ${usage.id}")
                        }
                        // DELETE: un uso abierto se cierra desde el probador.
                        IconButton(onClick = { onDelete(usage) }, enabled = !isOpen) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar registro ${usage.id}")
                        }
                    }
                    Text("Entrada: ${timeFormat.format(Date(usage.entryTime))}")
                    Text("Salida: ${usage.exitTime?.let { timeFormat.format(Date(it)) } ?: "En uso"}")
                    Text("Prendas: ${usage.itemCount} · ${usage.category}")
                    if (usage.wasEdited) {
                        Text(
                            "Registro corregido",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }
}

// FORMULARIO: agrega un uso anterior o corrige uno existente.
// usage == null significa "agregar".
@Composable
internal fun UsageDialog(
    usage: RoomUsageEntity?,
    rooms: List<FittingRoom>,
    errors: Map<String, String>, // Errores por campo enviados por el ViewModel.
    onDismiss: () -> Unit,
    onSubmit: (roomId: Int?, itemCount: String, category: String, entry: String, exit: String) -> Unit
) {
    // Un uso abierto todavía no tiene hora de salida.
    val isOpen = usage != null && usage.exitTime == null
    val key = usage?.id ?: -1L

    var roomId by rememberSaveable(key) { mutableStateOf(usage?.roomId) }
    var itemCount by rememberSaveable(key) { mutableStateOf(usage?.itemCount?.toString().orEmpty()) }
    var category by rememberSaveable(key) { mutableStateOf(usage?.category.orEmpty()) }
    // HORAS: TextFieldValue permite dejar el cursor al final después de
    // agregar los dos puntos; con un String el cursor quedaba antes del último dígito.
    var entry by rememberSaveable(key, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(timeFieldValue(usage?.let { UsageTime.format(it.entryTime) }.orEmpty()))
    }
    var exit by rememberSaveable(key, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(timeFieldValue(usage?.exitTime?.let { UsageTime.format(it) }.orEmpty()))
    }
    var roomMenu by remember { mutableStateOf(false) }
    var categoryMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (usage == null) "Agregar registro" else "Corregir registro N.º ${usage.id}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // PROBADOR
                Column {
                    OutlinedButton(
                        onClick = { roomMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isOpen
                    ) {
                        Icon(Icons.Default.RoomPreferences, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(rooms.firstOrNull { it.id == roomId }?.name ?: "Seleccionar probador")
                    }
                    DropdownMenu(expanded = roomMenu, onDismissRequest = { roomMenu = false }) {
                        rooms.forEach { room ->
                            DropdownMenuItem(
                                text = { Text(room.name) },
                                onClick = { roomId = room.id; roomMenu = false }
                            )
                        }
                    }
                    errors["room"]?.let { FieldError(it) }
                }

                // PRENDAS
                OutlinedTextField(
                    value = itemCount,
                    onValueChange = { itemCount = it.filter(Char::isDigit).take(2) },
                    label = { Text("Cantidad de prendas") },
                    leadingIcon = { Icon(Icons.Default.Inventory2, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = errors.containsKey("items"),
                    supportingText = { errors["items"]?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )

                // CATEGORÍA
                Column {
                    OutlinedButton(
                        onClick = { categoryMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.LocalMall, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(category.ifBlank { "Seleccionar categoría" })
                    }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        USAGE_CATEGORIES.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = { category = option; categoryMenu = false }
                            )
                        }
                    }
                    errors["category"]?.let { FieldError(it) }
                }

                // HORAS: se escriben solo los números; los dos puntos se agregan solos.
                OutlinedTextField(
                    value = entry,
                    onValueChange = { entry = timeFieldValue(it.text) },
                    label = { Text("Hora de entrada (HH:mm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = errors.containsKey("entry"),
                    supportingText = { errors["entry"]?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                if (isOpen) {
                    Text(
                        "Este uso sigue abierto: la salida se registra al finalizar el uso del probador.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    OutlinedTextField(
                        value = exit,
                        onValueChange = { exit = timeFieldValue(it.text) },
                        label = { Text("Hora de salida (HH:mm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = errors.containsKey("exit"),
                        supportingText = { errors["exit"]?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // ERROR DEL SERVIDOR
                errors["general"]?.let { FieldError(it) }
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(roomId, itemCount, category, entry.text, exit.text) }) {
                Text(if (usage == null) "Agregar" else "Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// HORA: da formato "HH:mm" a lo escrito y deja el cursor al final.
private fun timeFieldValue(text: String): TextFieldValue {
    val formatted = UsageTime.formatInput(text)
    return TextFieldValue(formatted, TextRange(formatted.length))
}

// ERROR: texto rojo bajo un campo del formulario.
@Composable
internal fun FieldError(message: String) {
    Text(
        message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(start = 14.dp, top = 4.dp)
    )
}
