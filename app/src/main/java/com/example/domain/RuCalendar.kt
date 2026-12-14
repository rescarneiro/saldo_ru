package com.example.domain

import org.json.JSONObject
import java.time.LocalDate

/**
 * Calendário oficial de pausas do RU, mantido no repositório em calendario/calendario-ru.json.
 *
 * Formato (datas AAAA-MM-DD, as duas incluídas na pausa):
 * {
 *   "atualizado": "2026-12-14",
 *   "pausas": [ { "inicio": "2026-12-17", "fim": "2027-01-06", "motivo": "Recesso de fim de ano" } ]
 * }
 */
object RuCalendar {

    /** Lê o arquivo. Lança exceção se ele estiver mal formado, para não substituir uma versão boa. */
    fun parse(json: String): List<Closure> {
        val root = JSONObject(json)
        val array = root.getJSONArray("pausas")
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val start = LocalDate.parse(o.getString("inicio"))
            val end = LocalDate.parse(o.getString("fim"))
            require(!end.isBefore(start)) { "Pausa com fim antes do início: $start a $end" }
            Closure(start, end, o.optString("motivo").trim().ifEmpty { "Pausa do RU" })
        }.sortedBy { it.start }
    }
}
