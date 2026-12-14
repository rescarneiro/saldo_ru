package com.example.data.backup

import com.example.data.model.LogType
import com.example.data.model.TicketLog
import com.example.data.model.title
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Formato de backup (JSON, para restaurar) e de planilha (CSV, para análise). */
object BackupCodec {
    private const val FORMAT = "saldo-ru-backup"
    private const val VERSION = 1
    private val KNOWN_TYPES = setOf(LogType.LUNCH, LogType.DINNER, LogType.RECHARGE, LogType.MANUAL_ADJUST)

    fun toJson(logs: List<TicketLog>, exportedAt: Long = System.currentTimeMillis()): String {
        val arr = JSONArray()
        logs.sortedWith(compareBy({ it.timestamp }, { it.id })).forEach { log ->
            arr.put(
                JSONObject()
                    .put("id", log.id)
                    .put("type", log.type)
                    .put("amount", log.amount)
                    .put("balanceAfter", log.balanceAfter)
                    .put("timestamp", log.timestamp)
                    .put("notes", log.notes)
            )
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("exportedAt", exportedAt)
            .put("logs", arr)
            .toString(2)
    }

    /** Lê um backup. Lança [IllegalArgumentException] com mensagem legível se o arquivo for inválido. */
    fun fromJson(text: String): List<TicketLog> {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("O arquivo não é um backup válido (JSON ilegível).")
        }
        require(root.optString("format") == FORMAT) { "O arquivo não é um backup do Saldo RU." }
        require(root.optInt("version") <= VERSION) { "Backup criado por uma versão mais nova do app." }
        val arr = root.optJSONArray("logs") ?: throw IllegalArgumentException("Backup sem registros.")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val type = o.getString("type")
            require(type in KNOWN_TYPES) { "Tipo de registro desconhecido: $type" }
            TicketLog(
                id = o.optInt("id", 0),
                type = type,
                amount = o.getInt("amount"),
                balanceAfter = o.getInt("balanceAfter"),
                timestamp = o.getLong("timestamp"),
                notes = o.optString("notes", "")
            )
        }
    }

    /** Planilha com separador ";" e BOM, para abrir corretamente no Excel/LibreOffice em português. */
    fun toCsv(logs: List<TicketLog>, zone: ZoneId = ZoneId.systemDefault()): String {
        val date = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        val time = DateTimeFormatter.ofPattern("HH:mm")
        val sb = StringBuilder("\uFEFF")
        sb.append("data;hora;tipo;descricao;variacao;saldo_apos;observacao\n")
        logs.sortedWith(compareBy({ it.timestamp }, { it.id })).forEach { log ->
            val dt = Instant.ofEpochMilli(log.timestamp).atZone(zone)
            val typeLabel = when (log.type) {
                LogType.LUNCH -> "almoco"
                LogType.DINNER -> "jantar"
                LogType.RECHARGE -> "recarga"
                LogType.MANUAL_ADJUST -> "ajuste"
                else -> log.type
            }
            sb.append(listOf(
                dt.format(date), dt.format(time), typeLabel, log.title,
                log.amount.toString(), log.balanceAfter.toString(), log.notes
            ).joinToString(";") { csvField(it) }).append('\n')
        }
        return sb.toString()
    }

    private fun csvField(s: String): String =
        if (s.any { it == ';' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
}
