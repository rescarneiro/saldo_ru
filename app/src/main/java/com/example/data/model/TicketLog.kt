package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Um lançamento no histórico.
 *
 * - Refeições e recargas guardam a variação em [amount]; [balanceAfter] é recalculado.
 * - Ajustes manuais ([LogType.MANUAL_ADJUST]) funcionam como "âncora": guardam o saldo
 *   informado pelo usuário em [balanceAfter], e [amount] é recalculado como a diferença.
 */
@Entity(tableName = "ticket_logs")
data class TicketLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String,
    val amount: Int,
    val balanceAfter: Int,
    val timestamp: Long,
    val notes: String
)

object LogType {
    const val LUNCH = "CONSUMPTION_LUNCH"
    const val DINNER = "CONSUMPTION_DINNER"
    const val RECHARGE = "RECHARGE"
    const val MANUAL_ADJUST = "MANUAL_ADJUST"
}

enum class Meal(val logType: String, val label: String) {
    LUNCH(LogType.LUNCH, "Almoço"),
    DINNER(LogType.DINNER, "Jantar");

    companion object {
        fun fromLogType(type: String): Meal? = entries.firstOrNull { it.logType == type }
    }
}

val TicketLog.meal: Meal? get() = Meal.fromLogType(type)
val TicketLog.isMeal: Boolean get() = meal != null

/** Título legível do lançamento, independente do texto livre em [TicketLog.notes]. */
val TicketLog.title: String
    get() = when (type) {
        LogType.LUNCH -> "Almoço"
        LogType.DINNER -> "Jantar"
        LogType.RECHARGE -> "Recarga de $amount ${if (amount == 1) "ticket" else "tickets"}"
        LogType.MANUAL_ADJUST -> "Saldo corrigido para $balanceAfter"
        else -> notes.ifBlank { type }
    }

/** Observação complementar, sem repetir o título. */
val TicketLog.detail: String?
    get() {
        val n = notes.trim()
        return n.ifEmpty { null }
    }
