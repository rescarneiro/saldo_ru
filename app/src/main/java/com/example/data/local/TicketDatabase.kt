package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.TicketLog

/**
 * Banco local do app (versão 1 do esquema).
 *
 * Não usa fallbackToDestructiveMigration, que apagaria os dados a cada mudança de estrutura.
 * Se a tabela mudar, aumente a versão e escreva uma Migration; o esquema atual fica
 * registrado em app/schemas.
 */
@Database(entities = [TicketLog::class], version = 1, exportSchema = true)
abstract class TicketDatabase : RoomDatabase() {
    abstract fun ticketDao(): TicketDao

    companion object {
        @Volatile
        private var INSTANCE: TicketDatabase? = null

        fun getInstance(context: Context): TicketDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TicketDatabase::class.java,
                    "ticket_database"
                ).build().also { INSTANCE = it }
            }
    }
}
