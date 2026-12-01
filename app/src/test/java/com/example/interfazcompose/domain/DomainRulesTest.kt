package com.example.interfazcompose.domain

import com.example.interfazcompose.domain.model.FittingRoom
import com.example.interfazcompose.domain.model.RoomStatus
import com.example.interfazcompose.domain.model.StoreWeather
import com.example.interfazcompose.domain.validation.AdminLoginValidator
import com.example.interfazcompose.domain.validation.AssignmentValidator
import com.example.interfazcompose.domain.validation.UsageTime
import com.example.interfazcompose.domain.validation.UsageValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// PRUEBAS UNITARIAS de las reglas de dominio: validadores, horas,
// límite de ocupación y lectura del clima.
class DomainRulesTest {

    private val minute = 60_000L

    // ---------- PROBADOR ----------
    // crea un probador ocupado con una hora de inicio definida. Comprueba que a los 29 minutos todavía
    // no supera el límite, que a los 30 minutos sí lo alcanza y que también funciona con un límite
    // personalizado de 10 minutos.

    @Test
    fun `un probador ocupado supera el limite a los 30 minutos`() {
        val start = 1_000_000L
        val room = FittingRoom(1, "Probador 01", RoomStatus.OCCUPIED, startedAt = start)

        assertFalse(room.hasExceededLimit(start + 29 * minute))
        assertTrue(room.hasExceededLimit(start + 30 * minute))
        assertTrue(room.hasExceededLimit(start + 10 * minute, limitMinutes = 10))
    }


    //Comprueba que un probador disponible, en limpieza o sin hora de inicio no sea considerado
    // como un probador que ha superado el límite, aunque se utilice una hora posterior.
    @Test
    fun `solo un probador ocupado y con hora de inicio puede superar el limite`() {
        val later = 100 * minute

        assertFalse(FittingRoom(1, "A", RoomStatus.AVAILABLE, startedAt = 0L).hasExceededLimit(later))
        assertFalse(FittingRoom(1, "A", RoomStatus.CLEANING, startedAt = 0L).hasExceededLimit(later))
        assertFalse(FittingRoom(1, "A", RoomStatus.OCCUPIED, startedAt = null).hasExceededLimit(later))
    }

    // ---------- ACCESO ----------

    // Comprueba que el acceso sea válido únicamente cuando se utiliza el usuario administrador
    // y la contraseña definida en AdminLoginValidator. También comprueba que se acepten espacios
    // alrededor del nombre de usuario y que se rechacen credenciales incorrectas.
    @Test
    fun `el acceso de administrador exige usuario y clave exactos`() {
        assertTrue(AdminLoginValidator.isValid("admin", AdminLoginValidator.PASSWORD))
        assertTrue(AdminLoginValidator.isValid("  admin ", AdminLoginValidator.PASSWORD))
        assertFalse(AdminLoginValidator.isValid("admin", "otra"))
        assertFalse(AdminLoginValidator.isValid("invitado", AdminLoginValidator.PASSWORD))
    }

    // ---------- ASIGNACIÓN ----------

    //Comprueba que el formulario no entregue errores cuando se selecciona un probador, se ingresa una
    // cantidad permitida de prendas y se indica una categoría.

    @Test
    fun `la asignacion valida no tiene errores`() {
        assertTrue(AssignmentValidator().validate(1, "12", "Vestuario").isEmpty())
        assertTrue(AssignmentValidator().validate(1, "1", "Calzado").isEmpty())
    }

    // Comprueba que el formulario identifique los tres campos incorrectos: probador, cantidad de prendas y
    // categoría. También verifica que se rechacen letras y cero prendas.
    @Test
    fun `la asignacion informa cada campo incorrecto`() {
        val errors = AssignmentValidator().validate(null, "13", " ")

        assertEquals(setOf("room", "items", "category"), errors.keys)
        assertTrue(AssignmentValidator().validate(1, "abc", "Calzado").containsKey("items"))
        assertTrue(AssignmentValidator().validate(1, "0", "Calzado").containsKey("items"))
    }

    // ---------- HORAS ----------

    //Acepta horas válidas, como 14:30, y rechaza valores incorrectos, como 24:00 o 12:60.
    @Test
    fun `parse acepta solo horas validas en formato HH mm`() {
        assertEquals(14 to 30, UsageTime.parse("14:30"))
        assertEquals(0 to 0, UsageTime.parse(" 00:00 "))
        assertEquals(9 to 5, UsageTime.parse("9:05"))

        assertNull(UsageTime.parse("24:00"))
        assertNull(UsageTime.parse("12:60"))
        assertNull(UsageTime.parse("12:5"))
        assertNull(UsageTime.parse("1230"))
        assertNull(UsageTime.parse("ab:cd"))
        assertNull(UsageTime.parse("12:cd"))
        assertNull(UsageTime.parse(""))
    }

    // Agrega los dos puntos al ingresar una hora y limita el contenido al formato esperado.
    @Test
    fun `formatInput agrega los dos puntos mientras se escribe`() {
        assertEquals("", UsageTime.formatInput(""))
        assertEquals("14", UsageTime.formatInput("14"))
        assertEquals("14:3", UsageTime.formatInput("143"))
        assertEquals("14:30", UsageTime.formatInput("14:30"))
        assertEquals("14:30", UsageTime.formatInput("14305x"))
    }

    //Comprueba que una hora pueda convertirse a milisegundos y luego recuperar su representación correctamente.
    @Test
    fun `toMillis y format son operaciones inversas dentro del mismo dia`() {
        val day = UsageTime.startOfDay(1_700_000_000_000L)

        val millis = UsageTime.toMillis(day + 5 * 60 * minute, "14:30")!!

        assertEquals(day + (14 * 60 + 30) * minute, millis)
        assertEquals("14:30", UsageTime.format(millis))
        assertEquals(day, UsageTime.startOfDay(millis))
        assertNull(UsageTime.toMillis(day, "99:99"))
    }

    // Verifica que se puedan avanzar o retroceder días completos y recuperar la fecha original.
    @Test
    fun `addDays avanza y retrocede dias completos`() {
        val day = UsageTime.startOfDay(1_700_000_000_000L)

        assertEquals(day, UsageTime.addDays(UsageTime.addDays(day, 3), -3))
        assertTrue(UsageTime.addDays(day, 1) > day)
        assertTrue(UsageTime.addDays(day, -1) < day)
    }

    // ---------- REGISTRO DEL HISTORIAL ----------

    //Comprueba que un historial con probador, prendas, categoría y horarios correctos no genere errores.
    @Test
    fun `un registro terminado valido no tiene errores`() {
        val errors = UsageValidator().validate(1, "4", "Vestuario", "10:00", "10:25", requireExit = true)

        assertTrue(errors.isEmpty())
    }
//Verifica que el validador identifique errores de probador, prendas, categoría, entrada y salida.
    @Test
    fun `el registro informa cada campo incorrecto`() {
        val errors = UsageValidator().validate(null, "0", "", "10", "xx", requireExit = true)

        assertEquals(setOf("room", "items", "category", "entry", "exit"), errors.keys)
    }
//Comprueba que no se permita registrar una hora de salida anterior a la entrada. También acepta horas iguales,
// según el código actual.
    @Test
    fun `la salida no puede ser anterior a la entrada`() {
        val validator = UsageValidator()

        val errors = validator.validate(1, "4", "Vestuario", "10:30", "10:00", requireExit = true)

        assertEquals("La salida no puede ser anterior a la entrada.", errors["exit"])
        assertTrue(validator.validate(1, "4", "Vestuario", "10:30", "10:30", requireExit = true).isEmpty())
    }

    // Comprueba que un historial todavía abierto no necesite hora de salida.
    @Test
    fun `un uso abierto no exige hora de salida`() {
        val errors = UsageValidator().validate(1, "4", "Vestuario", "10:30", "", requireExit = false)

        assertTrue(errors.isEmpty())
    }
// 	Verifica que una entrada incorrecta se identifique sin marcar erróneamente una salida que tiene formato válido.
    @Test
    fun `una salida valida con entrada invalida solo marca la entrada`() {
        val errors = UsageValidator().validate(1, "4", "Vestuario", "mal", "10:00", requireExit = true)

        assertEquals(setOf("entry"), errors.keys)
    }

    // ---------- CLIMA ----------

    // Comprueba que los códigos meteorológicos se traduzcan correctamente a descripciones como despejado, lluvia, nieve y tormenta.
    @Test
    fun `el codigo del clima se traduce a una descripcion`() {
        fun description(code: Int) = StoreWeather(20.0, 20.0, 0.0, code).description

        assertEquals("Despejado", description(0))
        assertEquals("Parcialmente nublado", description(2))
        assertEquals("Nublado", description(3))
        assertEquals("Niebla", description(45))
        assertEquals("Llovizna", description(53))
        assertEquals("Lluvia", description(63))
        assertEquals("Nieve", description(73))
        assertEquals("Chubascos", description(81))
        assertEquals("Chubascos de nieve", description(85))
        assertEquals("Tormenta", description(95))
        assertEquals("Sin información", description(-1))
    }

    // Comprueba que el sistema identifique condiciones de lluvia y genere consejos diferentes dependiendo de si el día está lluvioso, caluroso, frío o templado.
    @Test
    fun `el consejo al personal depende de la lluvia y la temperatura`() {
        assertTrue(StoreWeather(20.0, 20.0, 0.0, 61).isRainy)
        assertTrue(StoreWeather(20.0, 20.0, 0.0, 81).isRainy)
        assertTrue(StoreWeather(20.0, 20.0, 0.0, 96).isRainy)
        assertFalse(StoreWeather(20.0, 20.0, 0.0, 3).isRainy)

        assertTrue(StoreWeather(30.0, 30.0, 0.0, 61).staffTip.startsWith("Día de lluvia"))
        assertTrue(StoreWeather(30.0, 31.0, 0.0, 0).staffTip.startsWith("Día caluroso"))
        assertTrue(StoreWeather(8.0, 6.0, 0.0, 0).staffTip.startsWith("Día frío"))
        assertTrue(StoreWeather(20.0, 20.0, 0.0, 0).staffTip.startsWith("Clima templado"))
    }
}
