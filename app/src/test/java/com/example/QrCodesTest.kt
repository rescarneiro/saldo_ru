package com.example

import com.example.qr.QrCodes
import com.google.zxing.RGBLuminanceSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** O QR redesenhado pelo app precisa ser lido com o mesmo conteúdo do original. */
class QrCodesTest {

    /** Desenha a matriz em pixels (com margem branca), como a tela faz, e lê de volta. */
    private fun roundTrip(content: String, scale: Int = 6, inverted: Boolean = false): String? {
        val m = QrCodes.encode(content)
        val margin = 4 * scale
        val size = m.width * scale + 2 * margin
        val pixels = IntArray(size * size) { 0xFFFFFFFF.toInt() }
        for (y in 0 until m.height) for (x in 0 until m.width) if (m[x, y]) {
            for (dy in 0 until scale) for (dx in 0 until scale) {
                pixels[(margin + y * scale + dy) * size + margin + x * scale + dx] = 0xFF000000.toInt()
            }
        }
        if (inverted) for (i in pixels.indices) pixels[i] = pixels[i].inv() or 0xFF000000.toInt()
        return QrCodes.decode(RGBLuminanceSource(size, size, pixels))
    }

    @Test fun numeros() = assertEquals("6891", roundTrip("6891"))

    @Test fun textoComAcentosEUrl() {
        val c = "https://exemplo.invalid/carteirinha?id=2026001234&nome=João Conceição"
        assertEquals(c, roundTrip(c))
    }

    @Test fun conteudoLongo() {
        val c = "ID:" + "0123456789ABCDEF".repeat(12)
        assertEquals(c, roundTrip(c, scale = 3))
    }

    @Test fun qrClaroSobreFundoEscuro() = assertEquals("6891", roundTrip("6891", inverted = true))

    @Test fun imagemSemQr() {
        val pixels = IntArray(200 * 200) { if ((it / 7) % 2 == 0) 0xFF888888.toInt() else 0xFFFFFFFF.toInt() }
        assertNull(QrCodes.decode(RGBLuminanceSource(200, 200, pixels)))
    }
}
