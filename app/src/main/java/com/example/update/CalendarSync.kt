package com.example.update

import android.content.Context
import com.example.BuildConfig
import com.example.data.settings.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Baixa o calendário oficial de pausas do repositório (arquivo calendario/calendario-ru.json).
 * Nenhum dado do usuário é enviado. Se o arquivo estiver mal formado, a versão atual é mantida.
 */
object CalendarSync {

    private const val INTERVAL_MS = 12 * 60 * 60 * 1000L

    fun url(repo: String = BuildConfig.UPDATE_REPO) =
        "https://raw.githubusercontent.com/$repo/main/calendario/${AppSettings.CALENDAR_ASSET}"

    /** Devolve true se o calendário mudou. [force] ignora o intervalo mínimo entre consultas. */
    suspend fun sync(context: Context, force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val settings = AppSettings.getInstance(context)
        val now = System.currentTimeMillis()
        if (!force && now - settings.lastCalendarFetch < INTERVAL_MS) return@withContext false
        runCatching {
            val conn = (URL(url()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                useCaches = false
                setRequestProperty("User-Agent", "SaldoRU-Android")
            }
            try {
                if (conn.responseCode != HttpURLConnection.HTTP_OK) return@runCatching false
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                settings.lastCalendarFetch = now
                settings.setCalendarJson(body)
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
    }
}
