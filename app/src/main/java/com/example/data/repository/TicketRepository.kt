package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.TicketDatabase
import com.example.data.model.LogType
import com.example.data.model.Meal
import com.example.data.model.TicketLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId

/**
 * Toda escrita acontece numa transação e termina com [recomputeBalances], que refaz o saldo
 * de cada lançamento em ordem cronológica. Isso torna seguro excluir um lançamento antigo,
 * desfazer um toque acidental ou registrar uma refeição esquecida com data passada.
 */
class TicketRepository(
    private val db: TicketDatabase,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val dao = db.ticketDao()

    val logs: Flow<List<TicketLog>> = dao.observeAll()

    suspend fun currentBalance(): Int = dao.getLatest()?.balanceAfter ?: 0

    suspend fun addMeal(meal: Meal, timestamp: Long = clock(), notes: String = ""): TicketLog =
        insertAndRecompute(
            TicketLog(type = meal.logType, amount = -1, balanceAfter = 0, timestamp = timestamp, notes = notes)
        )

    suspend fun recharge(amount: Int, timestamp: Long = clock()): TicketLog {
        require(amount > 0) { "A recarga precisa ser positiva" }
        return insertAndRecompute(
            TicketLog(type = LogType.RECHARGE, amount = amount, balanceAfter = 0, timestamp = timestamp, notes = "")
        )
    }

    /** Define o saldo exato agora. Lançamentos anteriores a este ajuste não alteram o saldo depois dele. */
    suspend fun setBalance(target: Int, notes: String): TicketLog =
        insertAndRecompute(
            TicketLog(type = LogType.MANUAL_ADJUST, amount = 0, balanceAfter = target, timestamp = clock(), notes = notes)
        )

    /** Exclui um lançamento e devolve a cópia removida (para permitir "desfazer"). */
    suspend fun delete(id: Int): TicketLog? = db.withTransaction {
        val existing = dao.getById(id) ?: return@withTransaction null
        dao.deleteById(id)
        recomputeBalances()
        existing
    }

    /** Recoloca um lançamento excluído, com o mesmo id. */
    suspend fun restore(log: TicketLog): TicketLog = insertAndRecompute(log)

    suspend fun findMealOn(meal: Meal, date: LocalDate): TicketLog? {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return dao.findOfTypeBetween(meal.logType, start, end)
    }

    suspend fun getAllChronological(): List<TicketLog> = dao.getAllChronological()

    /** Substitui todo o histórico (restauração de backup). */
    suspend fun replaceAll(logs: List<TicketLog>) = db.withTransaction {
        dao.clearAll()
        dao.insertAll(logs)
        recomputeBalances()
    }

    suspend fun clearAll() = db.withTransaction { dao.clearAll() }

    private suspend fun insertAndRecompute(log: TicketLog): TicketLog = db.withTransaction {
        val id = dao.insert(log).toInt()
        recomputeBalances()
        dao.getById(id)!!
    }

    private suspend fun recomputeBalances() {
        val updated = recomputeChain(dao.getAllChronological())
        if (updated.isNotEmpty()) dao.updateAll(updated)
    }

    companion object {
        /**
         * Recalcula, em ordem cronológica, o saldo após cada lançamento.
         * Devolve apenas os lançamentos que mudaram.
         */
        fun recomputeChain(chronological: List<TicketLog>): List<TicketLog> {
            var running = 0
            val changed = mutableListOf<TicketLog>()
            for (log in chronological) {
                val fixed = if (log.type == LogType.MANUAL_ADJUST) {
                    log.copy(amount = log.balanceAfter - running)
                } else {
                    log.copy(balanceAfter = running + log.amount)
                }
                running = fixed.balanceAfter
                if (fixed != log) changed += fixed
            }
            return changed
        }
    }
}
