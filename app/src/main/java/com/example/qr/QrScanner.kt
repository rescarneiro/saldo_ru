package com.example.qr

import android.content.Context
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface ScanResult {
    data class Success(val content: String) : ScanResult
    data object Cancelled : ScanResult
    data class Failed(val message: String) : ScanResult
}

/**
 * Leitura pela câmera com o leitor do Google Play Services ("Google code scanner").
 * A câmera é aberta pelo próprio Play Services: o app não precisa da permissão de câmera
 * nem recebe as imagens, só o conteúdo do QR.
 */
object QrScanner {

    suspend fun scan(context: Context): ScanResult = suspendCancellableCoroutine { cont ->
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        val task = runCatching { GmsBarcodeScanning.getClient(context, options).startScan() }.getOrElse {
            cont.resume(ScanResult.Failed(UNAVAILABLE)); return@suspendCancellableCoroutine
        }
        task.addOnSuccessListener { barcode ->
            val text = barcode.rawValue
            cont.resume(if (text.isNullOrEmpty()) ScanResult.Failed("O QR code lido está vazio.") else ScanResult.Success(text))
        }.addOnCanceledListener {
            cont.resume(ScanResult.Cancelled)
        }.addOnFailureListener { e ->
            val msg = when ((e as? MlKitException)?.errorCode) {
                MlKitException.UNAVAILABLE -> "O leitor ainda está sendo baixado pelo Google Play. Tente de novo em instantes ou use uma foto."
                else -> UNAVAILABLE
            }
            cont.resume(ScanResult.Failed(msg))
        }
    }

    private const val UNAVAILABLE = "Não foi possível abrir o leitor. Tente usar uma foto da carteirinha."
}
