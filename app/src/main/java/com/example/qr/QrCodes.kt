package com.example.qr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

/**
 * Geração e leitura de QR codes (ZXing).
 *
 * O app guarda só o conteúdo lido da carteirinha (o texto dentro do QR) e desenha um QR novo
 * a partir dele. O desenho pode diferir do original (tamanho, máscara), mas o leitor do RU
 * lê o conteúdo, que é idêntico.
 */
object QrCodes {

    /** Matriz do QR para [content], sem margem (a margem branca é desenhada pela tela). */
    fun encode(content: String): BitMatrix {
        val hints = mutableMapOf<EncodeHintType, Any>(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 0,
        )
        // Só declara UTF-8 quando necessário: a declaração (ECI) confunde alguns leitores antigos.
        if (!StandardCharsets.ISO_8859_1.newEncoder().canEncode(content)) {
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
        }
        return QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
    }

    /** Procura um QR code numa imagem, tentando variações que ajudam em fotos. */
    fun decode(bitmap: Bitmap): String? {
        val candidates = buildList {
            add(bitmap)
            val longest = maxOf(bitmap.width, bitmap.height)
            // Fotos grandes: uma versão reduzida costuma ser lida com mais facilidade.
            if (longest > 1200) add(scaled(bitmap, 1200f / longest))
            if (longest > 700) add(scaled(bitmap, 700f / longest))
        }
        for (b in candidates) {
            val pixels = IntArray(b.width * b.height)
            b.getPixels(pixels, 0, b.width, 0, 0, b.width, b.height)
            decode(RGBLuminanceSource(b.width, b.height, pixels))?.let { return it }
        }
        return null
    }

    /** Leitura a partir de uma fonte de luminância (usada também nos testes, sem Android). */
    fun decode(source: LuminanceSource): String? {
        val hints = mapOf(
            DecodeHintType.TRY_HARDER to true,
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
        )
        val variants = listOf(source, source.invert()) // QR claro sobre fundo escuro
        for (s in variants) {
            for (binarizer in listOf(HybridBinarizer(s), GlobalHistogramBinarizer(s))) {
                try {
                    return QRCodeReader().decode(BinaryBitmap(binarizer), hints).text
                } catch (_: NotFoundException) {
                } catch (_: com.google.zxing.ChecksumException) {
                } catch (_: com.google.zxing.FormatException) {
                }
            }
        }
        return null
    }

    /** Lê o QR de uma imagem escolhida na galeria. Devolve null se não encontrar nenhum. */
    suspend fun decode(context: Context, uri: Uri): String? = withContext(Dispatchers.Default) {
        runCatching { loadBitmap(context, uri, maxSide = 2400) }.getOrNull()?.let { decode(it) }
    }

    private fun scaled(b: Bitmap, factor: Float): Bitmap =
        Bitmap.createScaledBitmap(b, (b.width * factor).toInt().coerceAtLeast(1), (b.height * factor).toInt().coerceAtLeast(1), true)

    private fun loadBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        // Sem correção de rotação: o leitor do ZXing reconhece o QR em qualquer orientação.
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }
}
