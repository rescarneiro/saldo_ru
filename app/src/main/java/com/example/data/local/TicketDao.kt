package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.TicketLog
import kotlinx.coroutines.flow.Flow

@Dao
interface TicketDao {
    @Query("SELECT * FROM ticket_logs ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<TicketLog>>

    @Query("SELECT * FROM ticket_logs ORDER BY timestamp ASC, id ASC")
    suspend fun getAllChronological(): List<TicketLog>

    @Query("SELECT * FROM ticket_logs ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun getLatest(): TicketLog?

    @Query("SELECT * FROM ticket_logs WHERE id = :id")
    suspend fun getById(id: Int): TicketLog?

    @Query(
        "SELECT * FROM ticket_logs WHERE type = :type AND timestamp >= :start AND timestamp < :end " +
            "ORDER BY timestamp DESC LIMIT 1"
    )
    suspend fun findOfTypeBetween(type: String, start: Long, end: Long): TicketLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: TicketLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<TicketLog>)

    @Update
    suspend fun updateAll(logs: List<TicketLog>)

    @Query("DELETE FROM ticket_logs WHERE id = :id")
    suspend fun deleteById(id: Int): Int

    @Query("DELETE FROM ticket_logs")
    suspend fun clearAll()
}
