package com.example

import com.example.qr.QrCodes
import com.google.zxing.RGBLuminanceSource
import org.junit.Assert.assertEquals
import org.junit.Test
import javax.imageio.ImageIO

/** Leitura de uma foto simulada: carteirinha inclinada, desfocada, com ruído e luz desigual. */
class QrPhotoTest {
    @Test fun fotoSimulada() {
        val img = ImageIO.read(javaClass.getResource("/qr_foto_simulada.jpg"))
        val px = img.getRGB(0, 0, img.width, img.height, null, 0, img.width)
        assertEquals("2026001234", QrCodes.decode(RGBLuminanceSource(img.width, img.height, px)))
    }
}
