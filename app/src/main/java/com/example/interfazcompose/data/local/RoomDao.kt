package com.example.interfazcompose.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// DAO: consultas de Room/SQLite. La base local es una copia de lo que
// entrega el backend, para que la pantalla siga mostrando datos sin conexión.
@Dao //notacion que le permite a la interfaz comportarse como un DAO, viene de room
interface RoomDao {

    // ---------- PROBADORES ----------

    // FLOW: observa los probadores y avisa cada vez que cambian.
    @Query("SELECT * FROM fitting_rooms ORDER BY id")
    fun observeAll(): Flow<List<RoomEntity>>

    // READ: lista los probadores una sola vez.
    @Query("SELECT * FROM fitting_rooms ORDER BY id")
    suspend fun getAll(): List<RoomEntity>

    // READ: busca un probador por su identificador.
    @Query("SELECT * FROM fitting_rooms WHERE id = :roomId LIMIT 1")
    suspend fun getRoom(roomId: Int): RoomEntity?

    // SAVE: inserta o reemplaza varios probadores.
    //OnConflict: si hay problemas reemplaza por el espacio sgte
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(rooms: List<RoomEntity>)

    // SAVE: inserta o reemplaza un probador.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(room: RoomEntity)

    // DELETE: quita los probadores que ya no existen en el servidor.
    @Query("DELETE FROM fitting_rooms WHERE id NOT IN (:keepIds)")
    suspend fun deleteRoomsNotIn(keepIds: List<Int>)

    // DELETE: vacía la tabla de probadores.
    @Query("DELETE FROM fitting_rooms")
    suspend fun deleteAllRooms()

    // ---------- HISTORIAL ----------

    // CREATE: inserta un registro del historial.
    @Insert
    suspend fun insertUsage(
        usage: RoomUsageEntity
    ): Long

    // SAVE: inserta o reemplaza los registros recibidos del servidor.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUsages(
        usages: List<RoomUsageEntity>
    )

    // UPDATE: viene de libreria room, permite actualizar a traves de una
    //corrutina que contiene parametros de entrada
    @Update
    suspend fun updateUsage(
        usage: RoomUsageEntity
    )

    // DELETE: quita los registros que ya no existen en el servidor.
    @Query("DELETE FROM fitting_room_usage WHERE id NOT IN (:keepIds)")
    suspend fun deleteUsagesNotIn(keepIds: List<Long>)

    // DELETE: vacía la tabla del historial.
    @Query("DELETE FROM fitting_room_usage")
    suspend fun deleteAllUsages()

    // READ: busca un registro por su identificador.
    @Query(
        "SELECT * FROM fitting_room_usage WHERE id = :usageId LIMIT 1"
    )
    suspend fun getUsageById(
        usageId: Long
    ): RoomUsageEntity?

    // READ: uso abierto (sin hora de salida) de un probador.
    @Query(
        """
        SELECT * FROM fitting_room_usage
        WHERE roomId = :roomId
        AND exitTime IS NULL
        ORDER BY entryTime DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getActiveUsage(
        roomId: Int
    ): RoomUsageEntity?

    // FLOW: usos de un probador dentro de un día.
    @Query(
        """
        SELECT * FROM fitting_room_usage
        WHERE roomId = :roomId
        AND entryTime >= :startTime
        AND entryTime < :endTime
        ORDER BY entryTime DESC, id DESC
        """
    )
    fun observeDailyUsage(
        roomId: Int,
        startTime: Long,
        endTime: Long
    ): Flow<List<RoomUsageEntity>>

    // FLOW: cantidad de usos de un probador dentro de un día.
    @Query(
        """
        SELECT COUNT(*) FROM fitting_room_usage
        WHERE roomId = :roomId
        AND entryTime >= :startTime
        AND entryTime < :endTime
        """
    )
    fun observeDailyUsageCount(
        roomId: Int,
        startTime: Long,
        endTime: Long
    ): Flow<Int>

    // FLOW: usos de todos los probadores dentro de un día.
    @Query(
        """
        SELECT * FROM fitting_room_usage
        WHERE entryTime >= :startTime
        AND entryTime < :endTime
        ORDER BY entryTime DESC, id DESC
        """
    )
    fun observeAllDailyUsage(
        startTime: Long,
        endTime: Long
    ): Flow<List<RoomUsageEntity>>
}
