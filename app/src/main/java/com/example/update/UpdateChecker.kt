package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Uma versão publicada no GitHub mais nova que a instalada. */
data class AvailableUpdate(
    val version: String,
    val notes: String,
    /** Link direto do APK da versão. */
    val downloadUrl: String,
    /** Página da versão no GitHub. */
    val pageUrl: String,
)

sealed interface UpdateCheckResult {
    data class Available(val update: AvailableUpdate) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

/**
 * Descobre a última versão publicada (GitHub Releases) sem usar a API do GitHub, que limita
 * consultas anônimas a 60 por hora por endereço de rede — pouco numa rede compartilhada, como
 * o Wi-Fi da universidade. Em vez disso, lê o redirecionamento de
 * `github.com/<repo>/releases/latest`, que aponta para `.../releases/tag/<versão>`.
 *
 * Cada versão publicada precisa ter a tag no formato `v2.2` e um arquivo anexado com o nome
 * exato [APK_NAME]. Nenhum dado do usuário é enviado.
 */
object UpdateChecker {

    const val APK_NAME = "Saldo-RU.apk"

    suspend fun check(repo: String, currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL("https://github.com/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "HEAD"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "SaldoRU-Android")
            }
            try {
                when (conn.responseCode) {
                    in 300..399 -> fromLocation(repo, conn.getHeaderField("Location"), currentVersion)
                        ?.let { UpdateCheckResult.Available(it) } ?: UpdateCheckResult.UpToDate
                    // 404: repositório sem nenhuma versão publicada (ou inexistente).
                    HttpURLConnection.HTTP_NOT_FOUND -> UpdateCheckResult.UpToDate
                    else -> UpdateCheckResult.Failed
                }
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(UpdateCheckResult.Failed)
    }

    /**
     * Interpreta o destino do redirecionamento. Devolve null se não houver versão publicada
     * ou se ela não for mais nova que a instalada.
     */
    fun fromLocation(repo: String, location: String?, currentVersion: String): AvailableUpdate? {
        if (location == null) return null
        val tag = location.substringAfter("/releases/tag/", missingDelimiterValue = "")
            .substringBefore('?').substringBefore('#').trimEnd('/')
        if (tag.isEmpty()) return null
        val version = java.net.URLDecoder.decode(tag, "UTF-8").removePrefix("v").removePrefix("V").trim()
        if (version.isEmpty() || !isNewer(version, currentVersion)) return null
        return AvailableUpdate(
            version = version,
            notes = "",
            downloadUrl = "https://github.com/$repo/releases/download/$tag/$APK_NAME",
            pageUrl = "https://github.com/$repo/releases/tag/$tag",
        )
    }

    /** Compara versões numéricas ("2.10" > "2.9"; "2.1" == "2.1.0"). */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.split('.', '-', ' ').map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
